package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.service.ModuleService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Orchestriert einen kompletten Semesterzyklus:
 * VL-Block 1 -> Reset VL-Progress -> VL-Block 2 -> Prüfungswahl -> Prüfungsphase
 * -> (optional) Wiederholungsfluss (VL-frei + Retake-Exam) -> Semester++.
 *
 * UI-Interaktion (Kartenauswahl/-reihenfolge) bleibt Aufgabe der View/Presenter.
 * Diese Klasse kümmert sich um Phasenwechsel, VL-Zwischenspeicher, Miniboss-Boni
 * und Abschlussauswertungen.
 */
public final class SemesterManager {

    private final GameService gameService;
    private final TurnManager turnManager;

    public SemesterManager(GameService gameService) {
        this.gameService = gameService;
        this.turnManager = new TurnManager(gameService);
    }

    public TurnManager getTurnManager() { return turnManager; }

    /** Ruft zu Semesterbeginn auf. Setzt Semester-Nummer, seed etc. */
    public void startNewSemester(GameContext ctx, long seed) {
        if (ctx.getSemester() <= 0) ctx.setSemester(1);
        ctx.setSemesterSeed(seed);
        System.out.println("[Semester] Start Semester " + ctx.getSemester() + " | seed=" + seed);
    }

    /** Startet einen Vorlesungsblock (VLZ). */
    public void startLectureBlock(GameContext ctx, long seed) {
        // Falls in VL1 bereits alles erledigt wurde, VL2 direkt überspringen.
        if (ctx.isAllSemesterModulesPreparedThisSemester()) {
            System.out.println("[Semester] All semester modules already prepared in previous lecture block – skipping lecture block.");
            return;
        }

        ctx.enableLectureProgressMode(true);
        turnManager.startRound(ctx, RoundPhaseType.LECTURE_PERIOD, seed);
    }

    /** Beendet einen Vorlesungsblock. VL-Mode bleibt bis zum Reset aktiv. */
    public void endLectureBlock(GameContext ctx) {
        ctx.enableLectureProgressMode(false);

        // Status am Ende dieses VL-Blocks bestimmen (gegen VL-Puffer des Blocks!)
        String pid = gameService.getCurrentPlayerId();
        Player player = ctx.getPlayer();
        List<String> sem = ctx.getSemesterModuleIds();
        boolean allPrepared = gameService.areAllSemesterModulesPrepared(pid, player, sem, ctx);
        ctx.setAllSemesterModulesPreparedThisSemester(allPrepared);

        if (sem != null && !sem.isEmpty()) {
            for (String mid : sem) {
                int haveVL = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
                int needVL = gameService.moduleGetMinibossRequiredLearning(pid, mid, player);
                if (haveVL >= needVL && needVL > 0) {
                    ctx.markLectureMinibossCleared(mid);
                }
            }
        }
    }

    /** Reset des VL-Zwischenspeichers zwischen VLZ1 -> VLZ2. */
    public void resetLectureProgress(GameContext ctx) {
        ctx.resetLectureProgress();
        System.out.println("[Semester] Lecture progress has been reset (between lecture blocks).");
    }

    /**
     * Markiert zu Beginn der Prüfungsphase je Modul den Miniboss-Startbonus,
     * wenn die VL-Miniboss-Schwelle erreicht wurde.
     * Danach wird der VL-Modus deaktiviert.
     */
    public void beginExamPhaseWithMinibossBonuses(GameContext ctx, long seed) {
        ctx.enableLectureProgressMode(false);

        List<String> enrolled = gameService.listEnrolledModuleIds(gameService.getCurrentPlayerId());
        if (enrolled != null && !enrolled.isEmpty()) {
            Player player = ctx.getPlayer();
            String pid = gameService.getCurrentPlayerId();

            // NEU: Vergabe basierend auf den gesetzten VL-Miniboss-Merkern
            for (String mid : enrolled) {
                if (ctx.isLectureMinibossCleared(mid)) {
                    int granted = gameService.moduleGrantMinibossExamStartBonus(pid, mid, player);
                    if (granted > 0) {
                        System.out.println("[Semester] Miniboss bonus granted for " + mid + ": +" + granted + " exam start points.");
                    }
                }
            }
        }

        ctx.clearLectureMinibossCleared();

        turnManager.startRound(ctx, RoundPhaseType.EXAMINATION_PERIOD, seed);
    }


    /**
     * Nimmt eine Liste der zu prüfenden Module entgegen und registriert sie.
     * Für Debug-Zwecke NICHT verpflichtend – kann auch extern geschehen.
     */
    public void registerExams(GameContext ctx, List<String> moduleIds) {
        if (moduleIds == null || moduleIds.isEmpty()) return;
        String pid = gameService.getCurrentPlayerId();
        for (String mid : moduleIds) {
            gameService.moduleRegisterForExam(pid, mid, ctx.getPlayer());
        }
        System.out.println("[Semester] Registered exams: " + moduleIds);
    }

    /** Bewertet alle registrierten Prüfungen am Ende der Prüfungsphase. */
    public void evaluateAllRegisteredExams(GameContext ctx) {
        String pid = gameService.getCurrentPlayerId();
        Player player = ctx.getPlayer();
        List<String> regs = gameService.listRegisteredModuleIds(pid);
        if (regs == null || regs.isEmpty()) {
            System.out.println("[Semester] No registered modules to evaluate.");
            return;
        }

        for (String mid : regs) {
            try {
                // deterministischer Seed pro (SemesterSeed, Modul)
                long seed = ctx.getSemesterSeed() * 31L + mid.hashCode();
                double roll = new Random(seed).nextDouble();

                ModuleService.ExamResult res = gameService.moduleEvaluate(
                        pid,
                        mid,
                        player,
                        new de.uniol.studycards.gamelogic.service.ModuleService.ExamContext(
                                player.get(ResourceType.STRESS).getCurrent(),
                                player.get(ResourceType.ENERGY).getCurrent(),
                                0,  // skillBonus (kann später genutzt werden)
                                0,  // difficulty (kann später genutzt werden)
                                roll
                        )
                );

                // Stress/Energie-Deltas anwenden
                if (res.deltaStress() != 0) {
                    player.applyToCurrentResource(ResourceType.STRESS, OperatorType.ADDITION, res.deltaStress());
                }
                if (res.deltaEnergy() != 0) {
                    OperatorType op = (res.deltaEnergy() >= 0) ? OperatorType.ADDITION : OperatorType.SUBTRACTION;
                    player.applyToCurrentResource(ResourceType.ENERGY, op, Math.abs(res.deltaEnergy()));
                }

                System.out.println("[Semester] Exam evaluated for " + mid + " -> passed=" + res.passed());
            } catch (Exception ex) {
                System.out.println("[Warn] Exam evaluation failed for " + mid + ": " + ex.getMessage());
            }
        }
    }


    /** Platzhalter für Wiederholungsfluss (VL-frei + Retake-Exam). */
    public void handleRetakeFlow(GameContext ctx, long seedLectureFree, long seedRetakeExam) {
        // TODO: Implementiere Vorlesungsfreie Zeit (CardPhaseType.BOTH od. eigener Flag) analog VL,
        // dann Retake-Prüfung analog EXAM, jedoch nur für nicht bestandene Module.
        // Semester wird NICHT hier erhöht; erst wenn kompletter Zyklus abgeschlossen ist.
        System.out.println("[TODO] Retake flow (lecture-free + retake exam) not implemented yet.");
    } // TODO, für Wiederholungsphasen

    /** Nach komplettem Zyklus (inkl. optionalem Retake) einmal Semester++ */
    public void incrementSemester(GameContext ctx) {
        int next = ctx.getSemester() + 1;
        ctx.setSemester(next);
        System.out.println("[Semester] Advanced to semester " + next);
    }
}
