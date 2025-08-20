package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.GameContext;

public class EffectDelayed {
    private String id;
    private String scope;      // NEXT_BOSS, NEXT_CARD, SELF, MODULE
    private String resourceType;
    private String operator;
    private int amount;
    private String expiresWhen; // ON_USE, END_OF_PHASE, END_OF_SEMESTER

    public EffectDelayed(String id, String scope, String resourceType,
                         String operator, int amount, String expiresWhen) {
        this.id = id;
        this.scope = scope;
        this.resourceType = resourceType;
        this.operator = operator;
        this.amount = amount;
        this.expiresWhen = expiresWhen;
    }

}