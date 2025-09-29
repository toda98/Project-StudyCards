package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.Module;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.resource.ResourceModule;

/**
 * Binds a player to a specific {@link Module} and tracks:
 * state (ENROLLED/IN_PROGRESS/PASSED/FAILED), bounded learning progress (0..required),
 * attempts, exam registration, and miniboss flags.
 */
public final class PlayerModule {
    private final String playerId;
    private final String moduleId;
    private ModuleState state;
    private final ResourceModule learningResource;
    private int attempts;
    private boolean examRegistered;
    private boolean minibossPassed;
    private boolean minibossSkillBonusPending;

    /**
     * Creates a player-module link with state ENROLLED and 0 progress.
     * Required learning (max) is computed from module/meta via {@link ResourceModule}.
     */
    public PlayerModule(String playerId, Module module, boolean hasMatchingSkill, GameParameters params) {
        this.playerId = playerId;
        this.moduleId = module.getModuleId();
        this.state = ModuleState.ENROLLED;
        this.learningResource = new ResourceModule(module, hasMatchingSkill, params);
        this.attempts = 0;
    }

    /**
     * Applies an operator to the module's learning progress (clamped to 0..required).
     * Division by zero throws {@link IllegalArgumentException}.
     * ENROLLED --> IN_PROGRESS as soon as progress > 0.
     */
    public void addLearning(OperatorType op, int value) {
        switch (op) {
            case ADDITION -> learningResource.increaseBy(value);
            case SUBTRACTION -> learningResource.increaseBy(-value);
            case MULTIPLICATION -> learningResource.setCurrent(learningResource.getCurrent() * value);
            case DIVISION -> {
                if (value == 0) throw new IllegalArgumentException("Division by zero");
                learningResource.setCurrent(learningResource.getCurrent() / value);
            }
            default -> throw new IllegalArgumentException("Unsupported operator: " + op);
        }

        // Transition ENROLLED -> IN_PROGRESS as soon as there is any progress > 0
        if (learningResource.getCurrent() > 0 && state == ModuleState.ENROLLED) {
            state = ModuleState.IN_PROGRESS;
        }
    }

    /** Recomputes required learning using the current module metadata and params. */
    public void recomputeRequiredLearning(Module module, boolean hasMatchingSkill, GameParameters params) {
        learningResource.recomputeMax(module, hasMatchingSkill, params);
        if (learningResource.getCurrent() > 0 && state == ModuleState.ENROLLED) {
            state = ModuleState.IN_PROGRESS;
        }
    }

    /**
     * Applies exam start progress granted by a miniboss win (always additive)
     * and marks miniboss flags (passed + bonus pending).
     * <p>Idempotenz wird vom Aufrufer (Service) sichergestellt.</p>
     */
    public void markMinibossPassed(int preLearningPoints) {
        addLearning(OperatorType.ADDITION, preLearningPoints); // ← Operator explizit
        this.minibossPassed = true;
        this.minibossSkillBonusPending = true;
    }

    /** True if current progress meets or exceeds the required learning. */
    public boolean meetsLearningRequirement() {
        return getLearningProgress() >= getLearningRequired();
    }

    public void markPassed() { state = ModuleState.PASSED; }
    public void markFailed() { state = ModuleState.FAILED; attempts++; }
    public void incrementAttempt() {
        this.attempts++;
    }

    // Getter & Setter
    public String getPlayerId() { return playerId; }
    public String getModuleId() { return moduleId; }
    public ModuleState getState() { return state; }
    public int getAttempts() { return attempts; }
    public int getLearningProgress() { return learningResource.getCurrent(); }
    public int getLearningRequired() { return learningResource.getMax(); }

    /** Registers/unregisters the module's exam for this player. */
    public void registerForExam() { this.examRegistered = true; }
    public void unregisterExam()  { this.examRegistered = false; }
    public boolean isExamRegistered() { return examRegistered; }

    /** Miniboss status and pending extra reward flag used by the service on exam pass. */
    public boolean isMinibossPassed() { return minibossPassed; }
    public boolean isMinibossSkillBonusPending() { return minibossSkillBonusPending; }
    public void clearMinibossSkillBonusPending() { this.minibossSkillBonusPending = false; }


}
