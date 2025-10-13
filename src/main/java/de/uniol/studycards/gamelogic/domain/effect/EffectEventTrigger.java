package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.TriggerTiming;

/**
 * Describes a probabilistic event trigger attached to a card/effect.
 * <p>
 * Fields:
 * <ul>
 *   <li><b>chance</b>: probability in [0,1] that the trigger fires</li>
 *   <li><b>eventTag</b>/<b>eventCardId</b>: identifies the event to emit</li>
 *   <li><b>triggerTiming</b>: when to evaluate/apply (e.g., IMMEDIATE, NEXT_BOSS, END_OF_TURN)</li>
 * </ul>
 * This class is a data holder; evaluation is done via {@link #shouldTrigger(double)}.
 */
public class EffectEventTrigger {
    private String id;
    private double chance;
    private String eventTag;
    private String eventCardId;
    private TriggerTiming triggerTiming; // IMMEDIATE, NEXT_BOSS, END_OF_TURN, ...

    /**
     * Returns true if a uniform roll in [0,1) is less than or equal to {@code chance}.
     * Callers are responsible for generating the roll (e.g., RNG.nextDouble()).
     */
    public boolean shouldTrigger(double roll) {
        return roll <= chance;
    }


    // ---------- Getter & Setter ----------
    public double getChance() {
        return chance;
    }
}
