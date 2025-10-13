package de.uniol.studycards.gamelogic.domain.effect;

/**
 * Single weighted option inside an {@link EffectChoiceGroup}.
 * <p>
 * {@code probability} is a weight (does not need to be normalized).
 * {@code effect} may be {@code null} if the option represents “no effect”.
 * </p>
 */
public class EffectChoiceOption {
    private String optionId;
    private double probability;
    private Effect effect;

    public EffectChoiceOption(String id, double probability, Effect effect) {
        this.optionId = id;
        this.probability = probability;
        this.effect = effect;
    }


    // ---------- Getter & Setter ----------
    public String getOptionId() { return optionId; }
    public double getProbability() { return probability; }
    public Effect getEffect() { return effect; }
}
