package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.CharacteristicRating;
import de.uniol.studycards.gamelogic.domain.effect.OperatorType;

import java.util.*;

/**
 * Pure service that computes cumulative skill deltas from star ratings,
 * using an injected mapping of characteristic → (skill bonus rules).
 * Stars are clamped per mapping; only ADDITION/SUBTRACTION are applied.
 */
public class CharacteristicService {

    private final Map<String, List<CharTraitSkillBonus>> bonusByTrait;

    public CharacteristicService(Map<String, List<CharTraitSkillBonus>> bonusByTrait) {
        this.bonusByTrait = bonusByTrait;
    }

    /**
     * Computes per-skill deltas for the given ratings.
     * <ul>
     *   <li>For each rating, stars are clamped via the mapping's rules.</li>
     *   <li>ADDITION adds {@code stars * perStar}; SUBTRACTION subtracts it.</li>
     *   <li>Other operators are ignored.</li>
     * </ul>
     *
     * @param ratings star ratings ({@code 0} means not selected)
     * @return map of {@code skillId → cumulative delta} (can be negative)
     */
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
