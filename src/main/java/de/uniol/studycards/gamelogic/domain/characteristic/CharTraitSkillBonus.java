package de.uniol.studycards.gamelogic.domain.characteristic;

import de.uniol.studycards.gamelogic.common.Clamp;
import de.uniol.studycards.gamelogic.domain.effect.OperatorType;

/**
 * Mapping from a characteristic to a skill bonus.
 * <p>
 * Stars are interpreted per mapping with clamping to {@code [valueMin, (valueMax != null ? valueMax : 3)]}.
 * {@code increments} denotes the per-star step and defaults to {@code 1} if {@code null} or ≤ 0.
 * Only ADDITION/SUBTRACTION are typically meaningful for star-based bonuses; other operators may be ignored by callers.
 * </p>
 */
public class CharTraitSkillBonus {
    public final String characteristicId;
    public final String skillId;
    public final OperatorType operator;
    public final int valueMin;
    public final Integer valueMax;
    public final Integer increments;

    /**
     * Creates a mapping. No validation beyond field assignment is performed.
     * Callers should ensure {@code valueMin <= valueMax} when {@code valueMax != null}.
     */
    public CharTraitSkillBonus(String characteristicId, String skillId, OperatorType operator,
                           int valueMin, Integer valueMax, Integer increments) {
        this.characteristicId = characteristicId;
        this.skillId = skillId;
        this.operator = operator;
        this.valueMin = valueMin;
        this.valueMax = valueMax;
        this.increments = increments;
    }

    /**
     * Clamps the given star count to this mapping's effective range
     * {@code [valueMin, (valueMax != null ? valueMax : 3)]}.
     *
     * @param stars raw star value
     * @return clamped star value within the effective range
     */
    public int clamp(int stars) {
        int max = (valueMax != null ? valueMax : 3);
        return Clamp.clampToRange(stars, valueMin, max);
    }

    /**
     * Returns the per-star increment; defaults to {@code 1} if {@code increments} is {@code null} or ≤ 0.
     */
    public int perStar() {
        return increments != null && increments > 0 ? increments : 1;
    }
}
