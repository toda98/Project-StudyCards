package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.CharacteristicRating;
import de.uniol.studycards.gamelogic.domain.effect.OperatorType;

import java.util.*;

public class CharacteristicService {

    private final Map<String, List<CharTraitSkillBonus>> bonusByTrait;

    public CharacteristicService(Map<String, List<CharTraitSkillBonus>> bonusByTrait) {
        this.bonusByTrait = bonusByTrait;
    }

    public Map<String, Integer> computeSkillDeltas(List<CharacteristicRating> ratings) {
        Map<String, Integer> deltas = new HashMap<>();

        for (CharacteristicRating r : ratings) {
            List<CharTraitSkillBonus> bonuses = bonusByTrait.getOrDefault(r.getCharacteristicRatingId(), List.of());
            for (CharTraitSkillBonus b : bonuses) {
                int starsClamped = b.clamp(r.getCharacteristicStars());
                if (b.operator == OperatorType.ADDITION) {
                    int delta = starsClamped * b.perStar();
                    deltas.merge(b.skillId, delta, Integer::sum);
                } else if (b.operator == OperatorType.SUBTRACTION) {
                    int delta = -(starsClamped * b.perStar());
                    deltas.merge(b.skillId, delta, Integer::sum);
                }
            }
        }
        return deltas;
    }
}
