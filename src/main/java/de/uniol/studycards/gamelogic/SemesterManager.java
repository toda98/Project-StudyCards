package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.service.ModuleService;
import de.uniol.studycards.gamelogic.util.GameLogger;

import java.util.List;
import java.util.Random;

/**
 * Orchestriert einen kompletten Semesterzyklus:
 * VL-Block 1 -> Reset VL-Progress -> VL-Block 2 -> Prüfungswahl -> Prüfungsphase
 * -> (optional) Wiederholungsfluss (VL-frei + Retake-Exam) -> Semester++.
 * <p>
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

    public void enrollModulesForSemester(String playerId, List<String> moduleIds, Player player) {
        if (moduleIds == null || moduleIds.isEmpty() || playerId == null || player == null) {
            System.out.println("[Semester] No modules to enroll or invalid input – skipping enrollment.");
            return;
        }

        // Zugriff auf GameContext über GameService
        GameContext ctx = gameService.getCurrentContext();
        if (ctx == null) {
            System.out.println("[Semester] GameContext missing – cannot enroll modules.");
            return;
        }

        // Module einschreiben
        gameService.requireModuleServiceReady();
        for (String mid : moduleIds) {
            try {
                gameService.getModuleService().enroll(playerId, mid, player);
            } catch (Exception ex) {
                System.out.println("[Warn] enroll(" + mid + ") skipped: " + ex.getMessage());
            }
        }

        // Semester-Modulliste im Context speichern
        ctx.setSemesterModuleIds(moduleIds);

        // Semester erhöhen
        int next = ctx.getSemester() + 1;
        ctx.setSemester(next);
        GameLogger.logIncrementSemester(next);

        System.out.println("[Semester] Player " + player.getPlayerName()
                + " enrolled in modules " + moduleIds
                + " | New semester = " + next);
    }

    public void startLectureBlock(GameContext ctx, long seed) {
        int block = ctx.getLectureBlockIndex();
        if (block <= 0) {
            ctx.setLectureBlockIndex(1);  // Start bei 1
        }

        // Falls in VL1 bereits alles erledigt wurde, VL2 direkt überspringen.
        if (ctx.isAllSemesterModulesPreparedThisSemester()) {
            System.out.println("[Semester] All semester modules already prepared in previous lecture block – skipping lecture block.");
            return;
        }

        ctx.activatePendingPhaseEnergyMods();
        ctx.activatePendingPhaseStress();
        ctx.activatePendingPhaseStressPerTurn();
        ctx.enableLectureProgressMode(true);
        ctx.setRoundPhase(RoundPhaseType.LECTURE_PERIOD);
        turnManager.startRound(ctx, seed);
    }

    public void endLectureBlock(GameContext ctx) {
        ctx.enableLectureProgressMode(false);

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

    public void resetLectureProgress(GameContext ctx) {
        ctx.resetLectureProgress();
        System.out.println("[Semester] Lecture progress has been reset (between lecture blocks).");
    }

    public void beginExamPhase(GameContext ctx, long seed) {
        ctx.enableLectureProgressMode(false);
        applyExamStartBonusesFromLecture(ctx);
        ctx.clearLectureMinibossCleared();
        ctx.activatePendingPhaseEnergyMods();
        ctx.activatePendingPhaseStress();
        ctx.activatePendingPhaseStressPerTurn();
        ctx.setRoundPhase(RoundPhaseType.EXAMINATION_PERIOD);
        turnManager.startRound(ctx, seed);
    }

    public void registerExams(GameContext ctx, List<String> moduleIds) {
        if (moduleIds == null || moduleIds.isEmpty()) return;
        String pid = gameService.getCurrentPlayerId();
        for (String mid : moduleIds) {
            gameService.moduleRegisterForExam(pid, mid, ctx.getPlayer());
        }
        System.out.println("[Semester] Registered exams: " + moduleIds);
    }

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
                        new ModuleService.ExamContext(
                                player.get(ResourceType.STRESS).getCurrent(),
                                player.get(ResourceType.ENERGY).getCurrent(),
                                0,  // skillBonus (kann später genutzt werden)
                                0,  // difficulty (kann später genutzt werden)
                                roll
                        )
                );

                if (res.passed()) {
                    ctx.enqueueEnergyModForNextSemester(+1, 3); // TODO in GameParameter auslagern
                }

                System.out.println("[Semester] Exam evaluated for " + mid + " -> passed = " + res.passed());
            } catch (Exception ex) {
                System.out.println("[Warn] Exam evaluation failed for " + mid + ": " + ex.getMessage());
            }
        }
    }

    public void startLectureFreeBlock(GameContext ctx, List<String> targetModuleIds, long seed) {
        // Retake-Kickoff: +10 Stress * #failed (einmalig zu Beginn der VL-freien Zeit)
        int stressKickoff = (targetModuleIds == null) ? 0 : (10 * targetModuleIds.size());
        if (stressKickoff != 0) ctx.enqueueStressForNextPhase(stressKickoff);

        // −1 MaxE pro failed Modul, Dauer je nach Attempts (1->0, 2->5, >=3->8)
        String pid = gameService.getCurrentPlayerId();
        if (targetModuleIds != null) {
            for (String mid : targetModuleIds) {
                int attempts = gameService.getModuleAttemptsOrZero(pid, mid);
                int turns = turnsForAttempts(attempts);
                if (turns > 0) {
                    ctx.enqueueEnergyModForNextPhase(-1, turns);
                }
            }
        }

        // Aktivieren & Phase starten
        ctx.activatePendingPhaseEnergyMods();
        ctx.activatePendingPhaseStress();
        ctx.activatePendingPhaseStressPerTurn();

        ctx.enableLectureProgressMode(true);        // lecture-like
        ctx.setSemesterModuleIds(targetModuleIds);  // Retake-Ziele
        ctx.setRoundPhase(RoundPhaseType.LECTURE_FREE_PERIOD);
        turnManager.startRound(ctx, seed);
    }

    public void beginRepeatExamPhase(GameContext ctx, List<String> moduleIds, long seed) {
        ctx.enableLectureProgressMode(false);

        // In der Retake-Exam-Phase erneut −1 MaxE je Modul (keine extra Stress-Spitze)
        String pid = gameService.getCurrentPlayerId();
        if (moduleIds != null) {
            for (String mid : moduleIds) {
                int attempts = gameService.getModuleAttemptsOrZero(pid, mid);
                int turns = turnsForAttempts(attempts);
                if (turns > 0) {
                    ctx.enqueueEnergyModForNextPhase(-1, turns);
                }
            }
        }

        // Aktivieren & Phase starten
        ctx.activatePendingPhaseEnergyMods();
        ctx.activatePendingPhaseStress();
        ctx.activatePendingPhaseStressPerTurn();

        // Registrieren (nur die failed-Module)
        registerExams(ctx, moduleIds);

        ctx.setRoundPhase(RoundPhaseType.REPEAT_EXAMINATION);
        turnManager.startRound(ctx, seed);
    }


    // ---------- Private Helpers ----------
    private void applyExamStartBonusesFromLecture(GameContext ctx) {
        List<String> enrolled = gameService.listEnrolledModuleIds(gameService.getCurrentPlayerId());
        if (enrolled == null || enrolled.isEmpty()) return;

        final Player player = ctx.getPlayer();
        final String pid    = gameService.getCurrentPlayerId();

        for (String mid : enrolled) {
            if (!ctx.isLectureMinibossCleared(mid)) continue;
            int granted = gameService.moduleGrantMinibossExamStartBonus(pid, mid, player);
            if (granted > 0) {
                System.out.println("[Semester] Miniboss bonus granted for " + mid + ": +" + granted + " exam start points.");
            }
        }
    }

    private int turnsForAttempts(int attempts) { // TODO in GameParameters auslagern
        if (attempts >= 3) return 8; // 3.+ Versuch
        if (attempts == 2) return 5; // 2. Versuch
        return 0;                    // 1. Versuch
    }


    // ---------- ConsoleTestMethods ----------
    public void startNewSemester(GameContext ctx, long seed) {
        if (ctx.getSemester() <= 0) ctx.setSemester(1);
        ctx.setSemesterSeed(seed);
        ctx.resetLectureBlockIndex();
        ctx.activatePendingNextSemesterEnergyMods();
        ctx.activatePendingNextSemesterStressPerTurn();
        ctx.applyHalfOfPendingPhaseStressAtSemesterStart();
        System.out.println("[Semester] Start Semester " + ctx.getSemester() + " | seed = " + seed);
    }

    public void incrementSemester(GameContext ctx) {
        int next = ctx.getSemester() + 1;
        ctx.setSemester(next);
        GameLogger.logIncrementSemester(next);
    }
}
