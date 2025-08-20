package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.GameContext;

public class EffectCondition {
    private String conditionId;
    private String conditionType;   // ALL_MINIBOSSES_DEFEATED, PHASE, SKILL_REQ, ...
    private String conditionParam;  // SkillName, Phase, ...

    public EffectCondition(String id, String conditionType, String conditionParam) {
        this.conditionId = id;
        this.conditionType = conditionType;
        this.conditionParam = conditionParam;
    }

    public boolean isSatisfied(GameContext context) {
        switch (conditionType) {
            case "PHASE" -> {
                return context.getCurrentPhase().name().equals(conditionParam);
            }
            case "SKILL_REQ" -> {
                return context.getPlayer().hasSkill(conditionParam);
            }
            case "ALL_MINIBOSSES_DEFEATED" -> {
                return context.hasDefeatedAllMiniBosses();
            }
            default -> throw new IllegalArgumentException("Unknown condition type: " + conditionType);
        }
    }
}
