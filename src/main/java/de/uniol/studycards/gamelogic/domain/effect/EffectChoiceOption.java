package de.uniol.studycards.gamelogic.domain.effect;

public class EffectChoiceOption {
    private String id;
    private double probability;
    private Effect effect;

    public EffectChoiceOption(String id, double probability, Effect effect) {
        this.id = id;
        this.probability = probability;
        this.effect = effect;
    }

    // Getter & Setter
    public String getId() { return id; }
    public double getProbability() { return probability; }
    public Effect getEffect() { return effect; }
}
