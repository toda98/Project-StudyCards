package de.uniol.studycards.gamelogic.domain.effect;

public class EffectChoiceOption {
    private String optionId;
    private double probability;
    private Effect effect;

    public EffectChoiceOption(String id, double probability, Effect effect) {
        this.optionId = id;
        this.probability = probability;
        this.effect = effect;
    }

    // Getter & Setter
    public String getOptionId() { return optionId; }
    public double getProbability() { return probability; }
    public Effect getEffect() { return effect; }
}
