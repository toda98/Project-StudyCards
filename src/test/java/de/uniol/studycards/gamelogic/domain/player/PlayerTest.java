package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    private static Player newPlayer(int energyMax, int energyStart, int stressMax, int stressStart) {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, energyMax, energyStart),
                new ResourcePlayer(ResourceType.STRESS, stressMax,  stressStart)
        );
    }

    @Test
    @DisplayName("MULTIPLICATION auf ENERGY multipliziert den aktuellen Wert")
    void multiplicationEnergy() {
        Player p = newPlayer(50, 4, 10, 0);
        p.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.MULTIPLICATION, 3);
        assertEquals(12, p.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    @DisplayName("DIVISION auf ENERGY dividiert den aktuellen Wert")
    void divisionEnergy() {
        Player p = newPlayer(50, 9, 10, 0);
        p.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.DIVISION, 2);
        assertEquals(9 / 2, p.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    @DisplayName("DIVISION durch 0 wirft IllegalArgumentException")
    void divisionByZeroThrows() {
        Player p = newPlayer(10, 6, 10, 0);
        assertThrows(IllegalArgumentException.class, () ->
                p.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.DIVISION, 0));
    }

    @Test
    @DisplayName("STRESS erreicht/überschreitet Max -> stressMaxed = true")
    void stressMaxedFlagWhenReachingMax() {
        Player p = newPlayer(10, 5, 10, 9);
        p.applyToCurrentRessource(ResourceType.STRESS, OperatorType.ADDITION, 1);
        assertEquals(10, p.get(ResourceType.STRESS).getCurrent());
        assertTrue(p.isStressMaxed());
    }

    @Test
    @DisplayName("STRESS überschreitet Max -> stressMaxed = true")
    void stressMaxedFlagWhenExceedingMax() {
        Player p = newPlayer(10, 5, 10, 9);
        p.applyToCurrentRessource(ResourceType.STRESS, OperatorType.ADDITION, 5);
        assertTrue(p.isStressMaxed());
    }

    @Test
    void energySubtractsAndClampsToZero() {
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESS, 100, 0)
        );

        testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.SUBTRACTION, 12);

        assertEquals(0, testPlayer.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    void stressAdditionClampsToMax() {
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 100, 99)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESS, OperatorType.ADDITION, 5);

        assertEquals(100, testPlayer.get(ResourceType.STRESS).getCurrent());
    }

    @Test
    void stressOverMax(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 100, 99)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESS, OperatorType.ADDITION, 999);

        assertTrue(testPlayer.isStressMaxed());

    }

    @Test
    void stressAddition(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESS, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESS, OperatorType.ADDITION, 10);

        assertEquals(60, testPlayer.get(ResourceType.STRESS).getCurrent());
    }

    @Test
    void stressSubtraction(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESS, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESS, OperatorType.SUBTRACTION, 10);

        assertEquals(40, testPlayer.get(ResourceType.STRESS).getCurrent());
    }

    @Test
    void energyAddition(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.ADDITION, 3);

        assertEquals(8, testPlayer.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    void energySubtraction(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESS, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.SUBTRACTION, 2);

        assertEquals(8, testPlayer.get(ResourceType.ENERGY).getCurrent());
    }
}
