package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.effect.EffectEventTrigger;
import de.uniol.studycards.gamelogic.domain.player.Player;

import java.util.Random;

public class GameContext {
    private final Player player;
    private final Random rng;
    private CardPhaseType currentPhase;

    public GameContext(Player player, long seed) {
        this.player = player;
        this.rng = new Random(seed);
        this.currentPhase = CardPhaseType.LECTURE; // default, oder setze es extern
    }

    public boolean hasDefeatedAllMiniBosses() { return false; }
    public boolean isPhase(String phase) {
        if (phase == null) return false;
        try {
            return currentPhase == CardPhaseType.valueOf(phase.trim());
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
    public boolean hasSkill(String skillId) { return false; }
    public boolean hasStatus(String statusId) { return false; }

    public void scheduleDelayedEffect(Object delayedEffect) {
        System.out.println("Scheduled delayed effect: " + delayedEffect);
    }

    public void fireEvent(EffectEventTrigger trig) {
        System.out.println("Triggered event: " + trig);
    }

    // Getter & Setter
    public Player getPlayer() { return player; }
    public Random getRng() { return rng; }
    public CardPhaseType getCurrentPhase() { return currentPhase; }
    public void setCurrentPhase(CardPhaseType currentPhase) { this.currentPhase = currentPhase; }
}
