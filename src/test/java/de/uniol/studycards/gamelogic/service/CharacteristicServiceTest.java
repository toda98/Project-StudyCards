package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.CharacteristicRating;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CharacteristicServiceTest {

    private static CharTraitSkillBonus bonus(String traitId, String skillId, OperatorType op,
                                             int valueMin, Integer valueMax, Integer increments) {
        return new CharTraitSkillBonus(traitId, skillId, op, valueMin, valueMax, increments);
    }

    @Test
    @DisplayName("ADDITION: Stars werden geklemmt; perStar wird angewendet (increments=2)")
    void additionWithClampingAndPerStar() {
        // Trait T1 --> Skill S1, min=0, max=3, perStar=2
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T1", List.of(bonus("T1", "S1", OperatorType.ADDITION, 0, 3, 2))
        );
        CharacteristicService svc = new CharacteristicService(map);

        // Rating mit 5 Sternen --> clamp auf 3 --> 3 * 2 = 6
        List<CharacteristicRating> ratings = List.of(new CharacteristicRating("T1", 5));
        Map<String, Integer> deltas = svc.computeSkillDeltas(ratings);

        assertEquals(1, deltas.size());
        assertEquals(6, deltas.get("S1"));
    }

    @Test
    @DisplayName("SUBTRACTION: negative Deltas; perStar default = 1 bei null")
    void subtractionNegativeWithDefaultPerStar() {
        // perStar=null --> perStar()=1
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T2", List.of(bonus("T2", "S2", OperatorType.SUBTRACTION, 0, 3, null))
        );
        CharacteristicService svc = new CharacteristicService(map);

        // 2 Sterne --> -2
        List<CharacteristicRating> ratings = List.of(new CharacteristicRating("T2", 2));
        Map<String, Integer> deltas = svc.computeSkillDeltas(ratings);

        assertEquals(-2, deltas.get("S2"));
    }

    @Test
    @DisplayName("perStar: <=0 wird als 1 behandelt")
    void perStarNonPositiveBecomesOne() {
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T3", List.of(bonus("T3", "S3", OperatorType.ADDITION, 0, 3, 0))
        );
        CharacteristicService svc = new CharacteristicService(map);

        // 3 Sterne, perStar=1 (Default) --> 3
        Map<String, Integer> deltas = svc.computeSkillDeltas(List.of(new CharacteristicRating("T3", 3)));
        assertEquals(3, deltas.get("S3"));
    }

    @Test
    @DisplayName("Andere Operatoren werden ignoriert (z. B. MULTIPLICATION)")
    void otherOperatorsAreIgnored() {
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T4", List.of(bonus("T4", "S4", OperatorType.MULTIPLICATION, 0, 3, 5))
        );
        CharacteristicService svc = new CharacteristicService(map);

        Map<String, Integer> deltas = svc.computeSkillDeltas(List.of(new CharacteristicRating("T4", 3)));
        assertTrue(deltas.isEmpty(), "Nicht-ADD/SUB Operatoren sollen ignoriert werden");
    }

    @Test
    @DisplayName("Aggregation: mehrere Traits auf dasselbe Skill werden aufsummiert")
    void aggregationAcrossMultipleTraitsToSameSkill() {
        Map<String, List<CharTraitSkillBonus>> map = new HashMap<>();
        map.put("T5A", List.of(
                bonus("T5A", "S5", OperatorType.ADDITION, 0, 3, 2) // 2 Sterne --> 4
        ));
        map.put("T5B", List.of(
                bonus("T5B", "S5", OperatorType.SUBTRACTION, 0, 3, 1) // 1 Stern --> -1
        ));

        CharacteristicService svc = new CharacteristicService(map);

        List<CharacteristicRating> ratings = List.of(
                new CharacteristicRating("T5A", 2),
                new CharacteristicRating("T5B", 1)
        );

        Map<String, Integer> deltas = svc.computeSkillDeltas(ratings);
        assertEquals(3, deltas.get("S5")); // 4 + (-1) = 3
    }

    @Test
    @DisplayName("Kein Mapping für Trait --> keine Änderung")
    void missingTraitMappingIsIgnored() {
        CharacteristicService svc = new CharacteristicService(Collections.emptyMap());
        Map<String, Integer> deltas = svc.computeSkillDeltas(List.of(new CharacteristicRating("UNKNOWN", 3)));
        assertTrue(deltas.isEmpty());
    }

    @Test
    @DisplayName("Clamping mit valueMin > 0: 0 Sterne werden auf valueMin hochgeklemmt")
    void clampingWithValueMinRaisesZero() {
        // min=1, max=null --> max=3 default
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T6", List.of(bonus("T6", "S6", OperatorType.ADDITION, 1, null, 1))
        );
        CharacteristicService svc = new CharacteristicService(map);

        // Rating 0 Sterne --> clamp auf 1 --> Delta = 1
        Map<String, Integer> deltas = svc.computeSkillDeltas(List.of(new CharacteristicRating("T6", 0)));
        assertEquals(1, deltas.get("S6"));
    }

    @Test
    @DisplayName("Clamping mit valueMax < Rating: begrenzt oben korrekt")
    void clampingWithValueMaxCapsHighRatings() {
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T7", List.of(bonus("T7", "S7", OperatorType.ADDITION, 0, 2, 3))
        );
        CharacteristicService svc = new CharacteristicService(map);

        // 5 Sterne --> clamp auf max=2 --> Delta = 2 * 3 = 6
        Map<String, Integer> deltas = svc.computeSkillDeltas(List.of(new CharacteristicRating("T7", 5)));
        assertEquals(6, deltas.get("S7"));
    }

    @Test
    @DisplayName("Mehrere Regeln für denselben Trait werden additiv angewendet")
    void multipleBonusesForSameTraitAccumulate() {
        // T8 hat zwei Regeln: + auf S8 (perStar=2) und - auf S9 (perStar=1)
        Map<String, List<CharTraitSkillBonus>> map = Map.of(
                "T8", List.of(
                        bonus("T8", "S8", OperatorType.ADDITION, 0, 3, 2),
                        bonus("T8", "S9", OperatorType.SUBTRACTION, 0, 3, 1)
                )
        );
        CharacteristicService svc = new CharacteristicService(map);

        Map<String, Integer> deltas = svc.computeSkillDeltas(List.of(new CharacteristicRating("T8", 2)));
        assertEquals(4, deltas.get("S8"));  // 2 * 2
        assertEquals(-2, deltas.get("S9")); // -(2 * 1)
    }
}
