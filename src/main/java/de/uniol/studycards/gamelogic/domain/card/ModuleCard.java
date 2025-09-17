package de.uniol.studycards.gamelogic.domain.card;

import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

public class ModuleCard extends Card {
    private int energyConsumption;
    private Effect[] cardEffect;
    private Skill[] cardCondition;
    private int cardConditionValue;
}
