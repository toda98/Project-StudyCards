package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.domain.effect.OperatorType;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerResourceTest {

    @Test
    void energySubtractsAndClampsToZero() {
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 0)
        );

        testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.SUBTRACT, 12);

        assertEquals(0, testPlayer.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    void stressAdditionClampsToMax() {
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 99)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESSLEVEL, OperatorType.ADDITION, 5);

        assertEquals(100, testPlayer.get(ResourceType.STRESSLEVEL).getCurrent());
    }

    @Test
    void stressOverMax(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 99)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESSLEVEL, OperatorType.ADDITION, 999);

        assertTrue(testPlayer.isStressMaxed());

    }

    @Test
    void stressAddition(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESSLEVEL, OperatorType.ADDITION, 10);

        assertEquals(60, testPlayer.get(ResourceType.STRESSLEVEL).getCurrent());
    }

    @Test
    void stressSubtraction(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.STRESSLEVEL, OperatorType.SUBTRACT, 10);

        assertEquals(40, testPlayer.get(ResourceType.STRESSLEVEL).getCurrent());
    }

    @Test
    void energyAddition(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.ADDITION, 3);

        assertEquals(8, testPlayer.get(ResourceType.ENERGY).getCurrent());
    }

    @Test
    void energySubtraction(){
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 50)
        );

        testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.SUBTRACT, 2);

        assertEquals(8, testPlayer.get(ResourceType.ENERGY).getCurrent());
    }



    @Test
    void divideByZeroThrows() {
        Player testPlayer = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 10),
                new ResourcePlayer(ResourceType.STRESSLEVEL, 100, 0)
        );

        assertThrows(IllegalArgumentException.class, () ->
                testPlayer.applyToCurrentRessource(ResourceType.ENERGY, OperatorType.DIVIDE, 0));
    }
}