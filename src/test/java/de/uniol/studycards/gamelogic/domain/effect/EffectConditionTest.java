package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.RoundPhaseType;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EffectConditionTest {

    private static Player basePlayer() {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 10, 0)
        );
    }

    /** Player-Stub mit frei definierbarem hasSkill-Verhalten */
    private static Player playerWithSkill(String skillIdToHave) {
        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 5),
                new ResourcePlayer(ResourceType.STRESS, 10, 0)
        ) {
            @Override public boolean hasSkill(String skillName) {
                return skillIdToHave != null && skillIdToHave.equals(skillName);
            }
        };
    }

    @Test
    @DisplayName("PHASE: true/false je nach aktueller Phase")
    void phaseCondition() {
        GameContext ctx = new GameContext(basePlayer(), 1L);
        ctx.setRoundPhase(RoundPhaseType.LECTURE_PERIOD);

        assertTrue(new EffectCondition("C1", "PHASE", "LECTURE_PERIOD").isSatisfied(ctx));
        assertFalse(new EffectCondition("C2", "PHASE", "EXAMINATION_PERIOD").isSatisfied(ctx));
    }

    @Test
    @DisplayName("SKILL_REQ: nutzt Player.hasSkill(..)")
    void skillReqCondition() {
        GameContext ctxTrue  = new GameContext(playerWithSkill("SK_TIME"), 1L);
        GameContext ctxFalse = new GameContext(basePlayer(), 1L);

        assertTrue(new EffectCondition("S1", "SKILL_REQ", "SK_TIME").isSatisfied(ctxTrue));
        assertFalse(new EffectCondition("S2", "SKILL_REQ", "SK_TIME").isSatisfied(ctxFalse));
    }

    @Test
    @DisplayName("ALL_MINIBOSSES_DEFEATED: delegiert an GameContext (Platzhalter = false)")
    void minibossesCondition() {
        GameContext ctx = new GameContext(basePlayer(), 1L);
        assertFalse(new EffectCondition("M1", "ALL_MINIBOSSES_DEFEATED", null).isSatisfied(ctx));
    }

    @Test
    @DisplayName("Unbekannter conditionType --> IllegalArgumentException")
    void unknownTypeThrows() {
        GameContext ctx = new GameContext(basePlayer(), 1L);
        EffectCondition cond = new EffectCondition("X1", "UNKNOWN", "foo");
        assertThrows(IllegalArgumentException.class, () -> cond.isSatisfied(ctx));
    }
}
