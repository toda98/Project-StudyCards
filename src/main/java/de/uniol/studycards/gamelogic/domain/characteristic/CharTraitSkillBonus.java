package de.uniol.studycards.gamelogic.domain.characteristic;

import de.uniol.studycards.gamelogic.domain.effect.OperatorType;

public class CharTraitSkillBonus {
    public final String characteristicId;
    public final String skillId;
    public final OperatorType operator;
    public final int valueMin;
    public final Integer valueMax;
    public final Integer increments;

    public CharTraitSkillBonus(String characteristicId, String skillId, OperatorType operator,
                           int valueMin, Integer valueMax, Integer increments) {
        this.characteristicId = characteristicId;
        this.skillId = skillId;
        this.operator = operator;
        this.valueMin = valueMin;
        this.valueMax = valueMax;
        this.increments = increments;
    }

    public int clamp(int stars) {
        int max = valueMax != null ? valueMax : 3;
        return Math.max(valueMin, Math.min(max, stars));
    }

    public int perStar() {
        return increments != null && increments > 0 ? increments : 1;
    }
}
