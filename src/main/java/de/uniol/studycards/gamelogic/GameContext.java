package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.effect.EffectEventTrigger;
import de.uniol.studycards.gamelogic.domain.player.Player;

import java.util.Random;

/**
 * Execution context for a running game session.
 * Holds the active {@link Player}, a deterministic RNG (seeded),
 * and the current phase.
 */
public class GameContext {
    private final Player player;
    private final Random rng;
    private CardPhaseType currentPhase;
    private String activeModuleId;

    /**
     * Creates a context with a deterministic RNG and default phase LECTURE.
     *
     * @param player active player
     * @param seed   seed for deterministic random behavior
     */
    public GameContext(Player player, long seed) {
        this.player = player;
        this.rng = new Random(seed);
        this.currentPhase = CardPhaseType.LECTURE; // TODO: Mit TurnManager verbinden
    }

    /** Placeholder: returns false until mini-boss tracking is implemented. */
    public boolean hasDefeatedAllMiniBosses() { return false; } // TODO: Mit PlayerModule verbinden

    /**
     * Returns true if {@code phase} parses to the current {@link CardPhaseType}.
     * Ignores leading/trailing whitespace; returns false for invalid names.
     */
    public boolean isPhase(String phase) {
        if (phase == null) return false;
        try {
            return currentPhase == CardPhaseType.valueOf(phase.trim());
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /** Placeholder: returns false until skill handling is implemented. */
    public boolean hasSkill(String skillId) { return false; } // TODO: Mit Skill verbinden

    /** Placeholder: returns false until status handling is implemented. */
    public boolean hasStatus(String statusId) { return false; } // TODO: Mit Req von FoS verbinden

    /**
     * Schedules a delayed effect (stub).
     * Replace with engine integration when available.
     */
    public void scheduleDelayedEffect(Object delayedEffect) {
        System.out.println("Scheduled delayed effect: " + delayedEffect); // TODO: Mit Effect und TurnManager/GameContex verbinden
    }

    /**
     * Fires an event (stub).
     * Replace with event system when available.
     */
    public void fireEvent(EffectEventTrigger trig) {
        System.out.println("Triggered event: " + trig); // TODO: Event implementieren
    }

    // Getter & Setter
    public Player getPlayer() { return player; }
    public Random getRng() { return rng; }
    public CardPhaseType getCurrentPhase() { return currentPhase; }
    public void setCurrentPhase(CardPhaseType currentPhase) { this.currentPhase = currentPhase; }
    public String getActiveModuleId() { return activeModuleId; }
    public void setActiveModuleId(String mid) { this.activeModuleId = mid; }
}
