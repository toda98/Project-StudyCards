package de.uniol.studycards.gamelogic.domain.effect;

public class EffectEventTrigger {
    private String id;
    private double chance;
    private String eventTag;
    private String eventCardId;
    private String triggerTiming; // IMMEDIATE, NEXT_BOSS, END_OF_TURN, ...

    public boolean shouldTrigger(double roll) {
        return roll <= chance;
    }


    // Getter & Setter
    public double getChance() {
        return chance;
    }
}
