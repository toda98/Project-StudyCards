package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EffectTest {

    private static Player newPlayer(int energyMax, int energyStart, int stressMax, int stressStart) {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, energyMax, energyStart),
                new ResourcePlayer(ResourceType.STRESS, stressMax,  stressStart)
        );
    }

    @Test
    @DisplayName("ADDITION auf ENERGY wirkt korrekt")
    void applyAdditionEnergy() {
        Player p = newPlayer(10, 5, 10, 0);
        Effect e = new Effect(ResourceType.ENERGY, OperatorType.ADDITION, 3);

        e.applyEffect(p);

        assertEquals(8, p.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    @DisplayName("SUBTRACTION auf STRESS wirkt korrekt")
    void applySubtractionStress() {
        Player p = newPlayer(10, 5, 10, 6);
        Effect e = new Effect(ResourceType.STRESS, OperatorType.SUBTRACTION, 2);

        e.applyEffect(p);

        assertEquals(4, p.get(ResourceType.STRESS).getCurrent());
        assertFalse(p.isStressMaxed());
    }

    @Test
    @DisplayName("DIVISION durch 0 propagiert Exception vom Player")
    void divisionByZeroPropagates() {
        Player p = newPlayer(10, 6, 10, 0);
        Effect e = new Effect(ResourceType.ENERGY, OperatorType.DIVISION, 0);

        assertThrows(IllegalArgumentException.class, () -> e.applyEffect(p));
    }
}
