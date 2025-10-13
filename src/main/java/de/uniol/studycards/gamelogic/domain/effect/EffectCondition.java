package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.GameContext;

/**
 * Parameterized condition evaluated against a {@link GameContext}.
 * <p>
 * {@code conditionType} is a string discriminator (e.g. "PHASE", "SKILL_REQ", "ALL_MINIBOSSES_DEFEATED").
 * {@code conditionParam} semantics depend on the type (e.g. phase name, required skill id).
 * </p>
 */
public class EffectCondition {
    private String conditionId;
    private String conditionType;   // e.g. PHASE, SKILL_REQ, ALL_MINIBOSSES_DEFEATED
    private String conditionParam;  // meaning depends on type (phase name, skill id, ...)

    public EffectCondition(String id, String conditionType, String conditionParam) {
        this.conditionId = id;
        this.conditionType = conditionType;
        this.conditionParam = conditionParam;
    }

    /**
     * Evaluates the condition against the given context.
     */
    public boolean isSatisfied(GameContext context) {
        switch (conditionType) {
            case "PHASE" -> {
                return context.getRoundPhase().name().equals(conditionParam);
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
