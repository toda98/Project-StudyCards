package de.uniol.studycards.gamelogic.domain.skill;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillTest {

    private static Skill newSkill(int max, int current) {
        return new Skill("SK_TIME", "Zeitmanagement", max, current, SkillType.INTERDISCIPLINARY);
    }

    @Test
    @DisplayName("Konstruktor: initialer Wert wird NICHT geklemmt")
    void constructorDoesNotClamp() {
        Skill s = newSkill(10, 15); // über max
        assertEquals(15, s.getSkillCurrentValue(), "Initialwert wird unverändert übernommen");
        assertEquals(10, s.getSkillMaxValue());
        assertEquals("SK_TIME", s.getSkillId());
        assertEquals("Zeitmanagement", s.getSkillName());
        assertEquals(SkillType.INTERDISCIPLINARY, s.getType());
    }

    @Test
    @DisplayName("add(): normaler Zuwachs innerhalb der Grenzen")
    void addWithinBounds() {
        Skill s = newSkill(10, 3);
        s.add(4);
        assertEquals(7, s.getSkillCurrentValue());
    }

    @Test
    @DisplayName("add(): Überschreitung wird auf max geklemmt")
    void addClampedToMax() {
        Skill s = newSkill(10, 9);
        s.add(5); // 9 + 5 = 14 -> clamp 10
        assertEquals(10, s.getSkillCurrentValue());
    }

    @Test
    @DisplayName("add(): negativer Zuwachs (Abzug) wird auf 0 geklemmt")
    void addNegativeClampedToZero() {
        Skill s = newSkill(10, 2);
        s.add(-5); // 2 - 5 = -3 -> clamp 0
        assertEquals(0, s.getSkillCurrentValue());
    }

    @Test
    @DisplayName("add(): Randwerte 0 und max bleiben stabil")
    void addEdgeValuesStable() {
        Skill s1 = newSkill(10, 0);
        s1.add(0);
        assertEquals(0, s1.getSkillCurrentValue());

        Skill s2 = newSkill(10, 10);
        s2.add(0);
        assertEquals(10, s2.getSkillCurrentValue());
    }

    @Test
    @DisplayName("add(): schrittweise Summation mit gemischten Vorzeichen")
    void addMixedSequence() {
        Skill s = newSkill(10, 5);
        s.add(3);   // 8
        s.add(-2);  // 6
        s.add(10);  // 16 -> 10
        s.add(-50); // -40 -> 0
        assertEquals(0, s.getSkillCurrentValue());
    }
}
