package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.common.OperatorType;

/**
 * Metadata for a single card effectKind (e.g., HAND/DRAW/TURN_FLOW),
 * operator (ADDITION/SUBTRACTION/...),
 * amount (e.g., +1 draw),
 * target (e.g., PLAYER, NEXT_CARD),
 * and optional module scoping via selectorModule/moduleId.
 */
public class EffectMeta {
    private final EffectKind kind;            // HAND/DRAW/TURN_FLOW/...
    private final OperatorType operator;      // ADDITION/SUBTRACTION/...
    private final int amount;                 // z.B. +1 Draw
    private final EffectTarget target;        // z.B. PLAYER, NEXT_CARD, CARD_RIGHT
    private final String selectorModule;      // Effect affects specific module(s) in CardGame
    private final String moduleId;            // Effect affects specific module in CardGame

    public EffectMeta(EffectKind kind, OperatorType operator, int amount,
                      EffectTarget target, String selectorModule, String moduleId) {
        this.kind = kind;
        this.operator = operator;
        this.amount = amount;
        this.target = target;
        this.selectorModule = selectorModule;
        this.moduleId = moduleId;
    }


    // ---------- Getter & Setter ----------
    public EffectKind getKind() { return kind; }
    public OperatorType getOperator() { return operator; }
    public int getAmount() { return amount; }
    public EffectTarget getTarget() { return target; }
    public String getSelectorModule() { return selectorModule; }
    public String getModuleId() { return moduleId; }
}
