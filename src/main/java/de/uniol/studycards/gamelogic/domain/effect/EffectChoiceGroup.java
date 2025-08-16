package de.uniol.studycards.gamelogic.domain.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class EffectChoiceGroup {
    private final String id;
    private final String pickMode; // aktuell nur "ONE"
    private final List<EffectChoiceOption> options = new ArrayList<>();

    public EffectChoiceGroup(String id, String pickMode) {
        this.id = id;
        this.pickMode = pickMode;
    }

    public void addOption(EffectChoiceOption option) {
        if (option != null) options.add(option);
    }

    public Effect pickRandomEffect(Random rng) {
        if (options.isEmpty()) return null;

        double total = 0.0;
        for (EffectChoiceOption o : options) total += o.getProbability();

        double roll = rng.nextDouble() * total;
        double acc = 0.0;
        for (EffectChoiceOption o : options) {
            acc += o.getProbability();
            if (roll <= acc) return o.getEffect();
        }

        return options.get(options.size() - 1).getEffect();
    }

    // Getter & Setter
    public String getId() { return id; }
    public String getPickMode() { return pickMode; }
    public List<EffectChoiceOption> getOptions() { return options; }
}
