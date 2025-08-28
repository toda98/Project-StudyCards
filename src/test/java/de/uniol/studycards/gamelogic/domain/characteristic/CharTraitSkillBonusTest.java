package de.uniol.studycards.gamelogic.domain.characteristic;

import de.uniol.studycards.gamelogic.common.OperatorType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CharTraitSkillBonusTest {

    @Test
    void clampUsesValueMaxWhenDefined() {
        CharTraitSkillBonus bonus = new CharTraitSkillBonus("CTR", "SK", OperatorType.ADDITION,
                1, 2, null);
        assertEquals(1, bonus.clamp(0));  // clamp hoch auf min=1
        assertEquals(2, bonus.clamp(5));  // clamp runter auf max=2
        assertEquals(2, bonus.clamp(2));  // innerhalb
    }

    @Test
    void clampDefaultsMaxTo3IfValueMaxIsNull() {
        CharTraitSkillBonus bonus = new CharTraitSkillBonus("CTR", "SK", OperatorType.ADDITION,
                0, null, null);
        assertEquals(0, bonus.clamp(-5));
        assertEquals(3, bonus.clamp(99));
    }

    @Test
    void perStarReturnsIncrementIfPositive() {
        CharTraitSkillBonus bonus = new CharTraitSkillBonus("CTR", "SK", OperatorType.ADDITION,
                0, 3, 2);
        assertEquals(2, bonus.perStar());
    }

    @Test
    void perStarDefaultsTo1IfNullOrNonPositive() {
        CharTraitSkillBonus b1 = new CharTraitSkillBonus("CTR", "SK", OperatorType.ADDITION,
                0, 3, null);
        CharTraitSkillBonus b2 = new CharTraitSkillBonus("CTR", "SK", OperatorType.ADDITION,
                0, 3, 0);
        CharTraitSkillBonus b3 = new CharTraitSkillBonus("CTR", "SK", OperatorType.ADDITION,
                0, 3, -5);

        assertEquals(1, b1.perStar());
        assertEquals(1, b2.perStar());
        assertEquals(1, b3.perStar());
    }
}
