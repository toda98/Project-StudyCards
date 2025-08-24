package de.uniol.studycards.gamelogic.domain.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Weighted choice group for effects. Currently supports pick mode "ONE":
 * selects exactly one option based on its probability.
 */
public class EffectChoiceGroup {
    private final String groupId;
    private final String pickMode; // aktuell nur "ONE"
    private final List<EffectChoiceOption> options = new ArrayList<>();

    public EffectChoiceGroup(String id, String pickMode) {
        this.groupId = id;
        this.pickMode = pickMode;
    }

    /** No options if {@code option} is {@code null}. */
    public void addOption(EffectChoiceOption option) {
        if (option != null) options.add(option);
    }

    /**
     * Picks one effect using weighted random selection (roulette wheel).
     * @throws IllegalStateException if there are no options or total probability <= 0
     */
    public Effect pickRandomEffect(Random rng) {
        if (options.isEmpty()) {
            throw new IllegalStateException("Choice group '" + groupId + "' has no options.");
        }

        double total = 0.0;
        for (EffectChoiceOption o : options) total += o.getProbability();

        if (total <= 0.0) {
            throw new IllegalStateException("Total probability <= 0 in choice group '" + groupId + "'.");
        }

        double roll = rng.nextDouble() * total;
        double acc = 0.0;
        for (EffectChoiceOption o : options) {
            acc += o.getProbability();
            if (roll <= acc) return o.getEffect();
        }

        return options.get(options.size() - 1).getEffect();
    }

    // Getter & Setter
    public String getGroupId() { return groupId; }
    public String getPickMode() { return pickMode; }
    public List<EffectChoiceOption> getOptions() { return options; }
}
