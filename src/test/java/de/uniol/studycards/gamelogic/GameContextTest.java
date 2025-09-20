package de.uniol.studycards.gamelogic;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameContextTest {

    private static Player newPlayer() {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 10, 0)
        );
    }

    @Test
    @DisplayName("Default-Phase ist LECTURE")
    void defaultPhaseIsLecture() {
        GameContext ctx = new GameContext(newPlayer(), 42L);
        assertEquals(CardPhaseType.LECTURE, ctx.getCurrentPhase());
        assertTrue(ctx.isPhase("LECTURE"));
    }

    @Test
    @DisplayName("isPhase: trimmt Whitespace und erkennt gültige Namen")
    void isPhaseTrimsAndParses() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        ctx.setCurrentPhase(CardPhaseType.EXAM);
        assertTrue(ctx.isPhase("  EXAM  "));
    }

    @Test
    @DisplayName("isPhase: invalid oder null --> false")
    void isPhaseInvalidOrNull() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        assertFalse(ctx.isPhase("NOT_A_PHASE"));
        assertFalse(ctx.isPhase(null));
    }

    @Test
    @DisplayName("Phase setzen/lesen funktioniert")
    void setGetPhase() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        ctx.setCurrentPhase(CardPhaseType.EXAM);
        assertEquals(CardPhaseType.EXAM, ctx.getCurrentPhase());
    }

    @Test
    @DisplayName("RNG ist deterministisch bei gleichem Seed")
    void rngDeterministic() {
        GameContext a = new GameContext(newPlayer(), 123L);
        GameContext b = new GameContext(newPlayer(), 123L);

        Random ra = a.getRng();
        Random rb = b.getRng();

        // vergleiche die ersten paar Werte
        for (int i = 0; i < 5; i++) {
            assertEquals(ra.nextInt(), rb.nextInt(), "RNG sequence mismatch at i=" + i);
        }
    }

    @Test
    @DisplayName("activeModuleId Getter/Setter")
    void activeModuleId() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        assertNull(ctx.getActiveModuleId());
        ctx.setActiveModuleId("inf800");
        assertEquals("inf800", ctx.getActiveModuleId());
    }

    @Test
    @DisplayName("Platzhalter-Methoden liefern false und werfen keine Exception")
    void placeholdersAreSafe() {
        GameContext ctx = new GameContext(newPlayer(), 1L);
        assertFalse(ctx.hasDefeatedAllMiniBosses());
        assertFalse(ctx.hasSkill("SK_ANY"));
        assertFalse(ctx.hasStatus("STAT_ANY"));

        // sollten nur loggen, keine Exception
        ctx.scheduleDelayedEffect("dummy");
        ctx.fireEvent(null);
    }
}
