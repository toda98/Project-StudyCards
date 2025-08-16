package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectChoiceGroupTest {

    @Test
    void testCoffeeCardChoiceGroup() {
        Effect e1 = new Effect(ResourceType.ENERGY, OperatorType.ADDITION, 5);
        Effect e2 = new Effect(ResourceType.STRESS, OperatorType.ADDITION, 10);

        EffectChoiceOption o1 = new EffectChoiceOption("opt1", 0.7, e1);
        EffectChoiceOption o2 = new EffectChoiceOption("opt2", 0.3, e2);

        EffectChoiceGroup group = new EffectChoiceGroup("cg1", "ONE", List.of(o1, o2));

        Random rng = new Random(42);
        int energyCount = 0;
        int stressCount = 0;

        for (int i = 0; i < 1000; i++) {
            Effect eff = group.pickRandomEffect(rng);
            if (eff.getAffectedResourceType() == ResourceType.ENERGY) energyCount++;
            else if (eff.getAffectedResourceType() == ResourceType.STRESS) stressCount++;
        }

        System.out.println("Energy chosen: " + energyCount);
        System.out.println("Stress chosen: " + stressCount);

        assertTrue(energyCount > stressCount); // grob prüfen, dass Verteilung stimmt
    }
}
