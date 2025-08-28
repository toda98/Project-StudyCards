package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.domain.module.ModuleState;

import static de.uniol.studycards.gamelogic.common.Clamp.clampToRange;

/**
 * Represents the association of a player with a specific module.
 *
 * <p>A {@code PlayerModule} tracks the player’s current state in the module
 * (e.g., enrolled, in progress, passed, failed), the learning progress (0–100),
 * and the number of attempts. It provides methods to update progress and
 * record outcomes.</p>
 *
 * <p>This class is mutable since the player’s progress and state can change
 * over time during the game.</p>
 */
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

    /**
     * Adds learning points to the module progress.
     * Progress is clamped to the range 0–100.
     * If progress increases from zero while enrolled,
     * the state changes to {@link ModuleState}.
     *
     * @param points learning points to add (can be negative to reduce progress)
     */
    public void addLearning(int points) {
        learningProgress = clampToRange(learningProgress + points, 0, 100);
        if (learningProgress > 0 && state == ModuleState.ENROLLED) {
            state = ModuleState.IN_PROGRESS;
        }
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
