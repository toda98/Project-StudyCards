package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerModuleTest {

    @Test
    @DisplayName("Initialzustand: ENROLLED, 0 Progress, 0 Attempts")
    void initialState() {
        PlayerModule pm = new PlayerModule("p1", "m1");
        assertEquals("p1", pm.getPlayerId());
        assertEquals("m1", pm.getModuleId());
        assertEquals(ModuleState.ENROLLED, pm.getState());
        assertEquals(0, pm.getLearningProgress());
        assertEquals(0, pm.getAttempts());
    }

    @Test
    @DisplayName("addLearning: Progress steigt und wird auf 0–100 geklemmt")
    void addLearningClamped() {
        PlayerModule pm = new PlayerModule("p1", "m1");

        pm.addLearning(50);
        assertEquals(50, pm.getLearningProgress());
        assertEquals(ModuleState.IN_PROGRESS, pm.getState());

        pm.addLearning(1000); // über Maximum
        assertEquals(100, pm.getLearningProgress());

        pm.addLearning(-200); // unter Minimum
        assertEquals(0, pm.getLearningProgress());
    }

    @Test
    @DisplayName("addLearning: ENROLLED wechselt bei >0 Progress nach IN_PROGRESS")
    void stateSwitchOnProgress() {
        PlayerModule pm = new PlayerModule("p1", "m1");
        assertEquals(ModuleState.ENROLLED, pm.getState());

        pm.addLearning(1);
        assertEquals(ModuleState.IN_PROGRESS, pm.getState());
    }

    @Test
    @DisplayName("markPassed setzt State = PASSED")
    void markPassedWorks() {
        PlayerModule pm = new PlayerModule("p1", "m1");
        pm.markPassed();
        assertEquals(ModuleState.PASSED, pm.getState());
    }

    @Test
    @DisplayName("markFailed setzt State = FAILED und erhöht Attempts")
    void markFailedIncrementsAttempts() {
        PlayerModule pm = new PlayerModule("p1", "m1");
        pm.markFailed();
        assertEquals(ModuleState.FAILED, pm.getState());
        assertEquals(1, pm.getAttempts());

        pm.markFailed();
        assertEquals(2, pm.getAttempts());
    }
}
