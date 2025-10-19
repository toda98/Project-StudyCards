package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.service.ModuleService;
import de.uniol.studycards.gamelogic.util.GameLogger;

import java.util.List;
import java.util.Random;

/**
 * Orchestrates a full semester cycle:
 * Lecture Block 1 --> reset lecture progress --> Lecture Block 2 --> exam selection --> exam phase
 * --> (optional) retake flow (lecture-free + retake exam) --> semester++.
 * <p>
 * UI interactions (card selection/order) remain the responsibility of the View/Presenter.
 * This class handles phase transitions, lecture-period buffering, miniboss bonuses,
 * and final evaluations.
 */
public final class SemesterManager {

    private final GameService gameService;
    private final TurnManager turnManager;

    public SemesterManager(GameService gameService) {
        this.gameService = gameService;
        this.turnManager = new TurnManager(gameService);
    }

    public void enrollModulesForSemester(String playerId, List<String> moduleIds, Player player) {
        if (moduleIds == null || moduleIds.isEmpty() || playerId == null || player == null) {
            System.out.println("[Semester] No modules to enroll or invalid input – skipping enrollment.");
            return;
        }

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

        ctx.setAllSemesterModulesPreparedThisSemester(false);

        System.out.println("[Semester] Player " + player.getPlayerName()
                + " enrolled in modules " + moduleIds
                + " | Semester = " + ctx.getSemester());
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

        gameService.clearLastBreakdowns();

        ctx.activateEnergyMaxModsForPhase();
        ctx.applyEnqueuedStressInstantForPhase();
        ctx.activateStressTicksForPhase();
        ctx.setLectureBufferModeEnabled(true);
        mirrorPreparedMinibossIntoLectureSnapshot(ctx);
        ctx.setRoundPhase(RoundPhaseType.LECTURE_PERIOD);
        turnManager.startRound(ctx, seed);
    }

    public void endLectureBlock(GameContext ctx) {
        ctx.setLectureBufferModeEnabled(false);

        String pid = gameService.getCurrentPlayerId();
        Player player = ctx.getPlayer();
        List<String> sem = ctx.getSemesterModuleIds();
        boolean allPrepared = gameService.areAllSemesterModulesPrepared(pid, player, sem, ctx);
        ctx.setAllSemesterModulesPreparedThisSemester(allPrepared);

        if (sem != null && !sem.isEmpty()) {
            for (String mid : sem) {
                int haveVL = ctx.getLectureBufferSnapshot().getOrDefault(mid, 0);
                int needVL = gameService.moduleGetMinibossRequiredLearning(pid, mid, player);
                if (haveVL >= needVL && needVL > 0) {
                    ctx.markLectureMinibossCleared(mid);
                }
            }
        }
    }

    public void resetLectureProgress(GameContext ctx) {
        ctx.resetLectureBuffer();
        System.out.println("[Semester] Lecture progress has been reset (between lecture blocks).");
    }

    public void beginExamPhase(GameContext ctx, long seed) {
        ctx.setLectureBufferModeEnabled(false);
        applyExamStartBonusesFromLecture(ctx);
        ctx.clearLectureMinibossCleared();
        gameService.clearLastBreakdowns();
        ctx.activateEnergyMaxModsForPhase();
        ctx.applyEnqueuedStressInstantForPhase();
        ctx.activateStressTicksForPhase();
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
                    ctx.enqueueEnergyMaxModForNextSemester(+1, 3); // TODO in GameParameter auslagern
                }

                System.out.println("[Semester] Exam evaluated for " + mid + " -> passed = " + res.passed());
            } catch (Exception ex) {
                System.out.println("[Warn] Exam evaluation failed for " + mid + ": " + ex.getMessage());
            }
        }
    }

    public void startLectureFreeBlock(GameContext ctx, List<String> targetModuleIds, long seed) {
        ctx.setLectureBufferModeEnabled(false);
        ctx.clearLectureMinibossCleared();
        ctx.resetLectureBuffer();
        ctx.setAllSemesterModulesPreparedThisSemester(false);
        gameService.clearLastBreakdowns();

        // Retake-Kickoff: +10 Stress * #failed (einmalig zu Beginn der VL-freien Zeit)
        int stressKickoff = (targetModuleIds == null) ? 0 : (10 * targetModuleIds.size());
        if (stressKickoff != 0) ctx.enqueueStressInstantForNextPhase(stressKickoff);

        // −1 MaxE pro failed Modul, Dauer je nach Attempts (1->0, 2->5, >=3->8)
        String pid = gameService.getCurrentPlayerId();
        if (targetModuleIds != null) {
            for (String mid : targetModuleIds) {
                int attempts = gameService.getModuleAttemptsOrZero(pid, mid);
                int turns = turnsForAttempts(attempts);
                if (turns > 0) {
                    ctx.enqueueEnergyMaxModForNextPhase(-1, turns);
                }
            }
        }

        // Aktivieren & Phase starten
        ctx.activateEnergyMaxModsForPhase();
        ctx.applyEnqueuedStressInstantForPhase();
        ctx.activateStressTicksForPhase();

        ctx.setLectureBufferModeEnabled(true); // lecture-like
        ctx.setSemesterModuleIds(targetModuleIds); // Retake-Ziele
        ctx.setRoundPhase(RoundPhaseType.LECTURE_FREE_PERIOD);
        turnManager.startRound(ctx, seed);
    }

    public void beginRepeatExamPhase(GameContext ctx, List<String> moduleIds, long seed) {
        ctx.setLectureBufferModeEnabled(false);
        gameService.clearLastBreakdowns();

        // In der Retake-Exam-Phase erneut −1 MaxE je Modul (keine extra Stress-Spitze)
        String pid = gameService.getCurrentPlayerId();
        if (moduleIds != null) {
            for (String mid : moduleIds) {
                int attempts = gameService.getModuleAttemptsOrZero(pid, mid);
                int turns = turnsForAttempts(attempts);
                if (turns > 0) {
                    ctx.enqueueEnergyMaxModForNextPhase(-1, turns);
                }
            }
        }

        // Aktivieren & Phase starten
        ctx.activateEnergyMaxModsForPhase();
        ctx.applyEnqueuedStressInstantForPhase();
        ctx.activateStressTicksForPhase();

        // Registrieren (nur die failed-Module)
        registerExams(ctx, moduleIds);

        ctx.setRoundPhase(RoundPhaseType.REPEAT_EXAMINATION);
        turnManager.startRound(ctx, seed);
    }

    public PhaseTransitionType checkAndAdvancePhase(GameContext ctx) {
        if (ctx == null) return PhaseTransitionType.NONE;
        RoundPhaseType phase = ctx.getRoundPhase();

        if (!isPhaseEnded(ctx, phase)) {
            return PhaseTransitionType.NONE;
        }

        return switch (phase) {
            case LECTURE_PERIOD -> handleLecturePeriodEnd(ctx);
            case EXAMINATION_PERIOD -> handleExaminationPeriodEnd(ctx);
            case LECTURE_FREE_PERIOD -> handleLectureFreePeriodEnd(ctx);
            case REPEAT_EXAMINATION -> handleRepeatExamEnd(ctx);
        };
    }

    public void skipRetakeAndAdvanceSemester(GameContext ctx, long newSeed) {
        System.out.println("[Semester] Player skipped retake -> advancing to next semester.");
        endAllActivePhase(ctx);
        if (turnManager != null) {
            turnManager.endPhase(ctx);
        }
        startNewSemester(ctx, newSeed);
    }

    public void startRetakeFlow(GameContext ctx, List<String> failedModules, long seed) {
        if (failedModules == null || failedModules.isEmpty()) {
            System.out.println("[Semester] No failed modules for retake – skipping retake.");
            skipRetakeAndAdvanceSemester(ctx, seed);
            return;
        }

        System.out.println("[Semester] Starting retake flow for failed modules: " + failedModules);
        startLectureFreeBlock(ctx, failedModules, seed);
    }

    public void startNewSemester(GameContext ctx, long seed) {
        incrementSemester(ctx);

        if (turnManager != null) {
            turnManager.endPhase(ctx);
        }

        gameService.clearLastBreakdowns();

        ctx.setRoundPhase(null);

        if (ctx.getSemester() <= 0) ctx.setSemester(1);
        ctx.setSemesterSeed(seed);

        // Clean state für das neue Semester
        ctx.resetLectureBlockIndex();
        ctx.setAllSemesterModulesPreparedThisSemester(false);
        ctx.activateEnergyMaxModsForNextSemester();
        ctx.activateStressTicksForNextSemester();
        ctx.applyHalfOfEnqueuedStressInstantAtSemesterStart();

        // VL-spezifische Marker leeren (wie bei "Ende aller aktiven Phasen")
        ctx.setLectureBufferModeEnabled(false);
        ctx.clearLectureMinibossCleared();
        ctx.resetLectureBuffer();
        ctx.setSemesterModuleIds(List.of());

        System.out.println("[Semester] Start Semester " + ctx.getSemester() + " | seed = " + seed);
    }

    public void incrementSemester(GameContext ctx) {
        int next = ctx.getSemester() + 1;
        ctx.setSemester(next);
        GameLogger.logIncrementSemester(next);
    }


    // ---------- Getter & Setter ----------
    public TurnManager getTurnManager() { return turnManager; }


    // ---------- Private Methods ----------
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

    private PhaseTransitionType handleLecturePeriodEnd(GameContext ctx) {
        boolean allPrepared = gameService.areAllSemesterModulesPrepared();
        boolean reachedTurnLimit = (turnManager.getTurnCounter() >= gameService.getGameParameters().getPhaseTurnsPerRound());

        if (allPrepared) {
            endLectureBlock(ctx);
            System.out.println("[Flow] All modules prepared --> exam selection required.");
            return PhaseTransitionType.EXAM_SELECTION_REQUIRED;
        }

        if (reachedTurnLimit) {
            endLectureBlock(ctx);

            // VL-Progress zwischen VL1 und VL2 zurücksetzen
            int nextBlock = ctx.getLectureBlockIndex() + 1;
            if (nextBlock <= gameService.getGameParameters().getPhaseLectureRounds()) {
                resetLectureProgress(ctx);
                ctx.setLectureBlockIndex(nextBlock);

                long seedNext = ctx.getSemesterSeed() + 111L * (nextBlock + 1);
                startLectureBlock(ctx, seedNext);

                System.out.println("[Flow] Lecture block " + nextBlock + " started.");
                return PhaseTransitionType.LECTURE_BLOCK_CONTINUES;
            } else {
                // Kein weiterer VL-Block vorhanden --> zur Prüfungswahl
                System.out.println("[Flow] Lecture blocks finished -> exam selection required.");
                return PhaseTransitionType.EXAM_SELECTION_REQUIRED;
            }
        }
        return PhaseTransitionType.NONE;
    }

    private PhaseTransitionType handleExaminationPeriodEnd(GameContext ctx) {
        evaluateAllRegisteredExams(ctx);

        String pid = gameService.getCurrentPlayerId();
        List<String> retakeCandidates = gameService.getRetakeCandidateModuleIds(pid);

        if (retakeCandidates.isEmpty()) {
            System.out.println("[Flow] Alle relevanten Module erledigt -> Neues Semester wird gestartet.");
            startNewSemester(ctx, System.currentTimeMillis());
            return PhaseTransitionType.NEXT_SEMESTER_STARTED;
        } else {
            System.out.println("[Flow] Retake-Kandidaten vorhanden (failed oder nicht gewählt): " + retakeCandidates
                    + " -> Retake-Selection erforderlich.");
            return PhaseTransitionType.RETAKE_SELECTION_REQUIRED;
        }
    }

    private PhaseTransitionType handleLectureFreePeriodEnd(GameContext ctx) {
        List<String> failed = ctx.getSemesterModuleIds();
        if (failed == null || failed.isEmpty()) {
            System.out.println("[Flow] Keine Module für Wiederholungsprüfungen -> Neues Semester.");
            startNewSemester(ctx, System.currentTimeMillis());
            return PhaseTransitionType.NEXT_SEMESTER_STARTED;
        }
        System.out.println("[Flow] Retake-Lecture-Ende -> Wechsel zur Wiederholungsprüfungsphase.");
        beginRepeatExamPhase(ctx, failed, ctx.getSemesterSeed() * 17L + 9L);
        return PhaseTransitionType.REPEAT_EXAMINATION_STARTED;
    }

    private PhaseTransitionType handleRepeatExamEnd(GameContext ctx) {
        evaluateAllRegisteredExams(ctx);
        startNewSemester(ctx, System.currentTimeMillis());
        return PhaseTransitionType.NEXT_SEMESTER_STARTED;
    }

    private void endAllActivePhase(GameContext ctx) {
        ctx.setLectureBufferModeEnabled(false);
        ctx.clearLectureMinibossCleared();
        ctx.resetLectureBuffer();
        ctx.setSemesterModuleIds(List.of());
    }

    private boolean isPhaseEnded(GameContext ctx, RoundPhaseType phase) {
        if (phase == null) return false;

        int turns = turnManager.getTurnCounter();
        int maxTurns = gameService.getGameParameters().getPhaseTurnsPerRound();
        boolean stressBreak = ctx.getPlayer().isStressMaxed();

        return switch (phase) {
            case LECTURE_PERIOD, LECTURE_FREE_PERIOD -> {
                boolean allPrepared = gameService.areAllSemesterModulesPrepared();
                yield stressBreak || allPrepared || turns >= maxTurns;
            }
            case EXAMINATION_PERIOD, REPEAT_EXAMINATION -> {
                boolean allComplete = gameService.areAllRegisteredModulesComplete(
                        gameService.getCurrentPlayerId(), ctx.getPlayer());
                yield stressBreak || allComplete || turns >= maxTurns;
            }
        };
    }

    private void mirrorPreparedMinibossIntoLectureSnapshot(GameContext ctx) {
        List<String> sem = ctx.getSemesterModuleIds();
        if (sem == null || sem.isEmpty()) return;

        Player player = ctx.getPlayer();
        String pid    = gameService.getCurrentPlayerId();

        for (String mid : sem) {
            if (!ctx.isLectureMinibossCleared(mid)) continue;

            int required = gameService.moduleGetMinibossRequiredLearning(pid, mid, player);
            int have     = ctx.getLectureBufferSnapshot().getOrDefault(mid, 0);
            int delta    = Math.max(0, required - have);
            if (delta > 0) {
                // addLectureProgress setzt auf „voll“, weil nach Reset have==0 ist
                ctx.addLectureBuffer(mid, delta);
            }
        }
    }
}
