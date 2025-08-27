package de.uniol.studycards.gamelogic.domain.module;

public final class PlayerModule {
    private final String playerId;
    private final String moduleId;
    private ModuleState state;
    private int learningProgress; // 0..100
    private int attempts;

    public PlayerModule(String playerId, String moduleId) {
        this.playerId = playerId;
        this.moduleId = moduleId;
        this.state = ModuleState.ENROLLED;
        this.learningProgress = 0;
        this.attempts = 0;
    }

    public void addLearning(int points) {
        learningProgress = Math.max(0, Math.min(100, learningProgress + points));
        if (learningProgress > 0 && state == ModuleState.ENROLLED) state = ModuleState.IN_PROGRESS;
    }
    public void markPassed() { state = ModuleState.PASSED; }
    public void markFailed() { state = ModuleState.FAILED; attempts++; }

    // Getter & Setter
    public String getPlayerId() { return playerId; }
    public String getModuleId() { return moduleId; }
    public ModuleState getState() { return state; }
    public int getLearningProgress() { return learningProgress; }
    public int getAttempts() { return attempts; }
}
