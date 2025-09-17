package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

/**
 * Descriptor for a delayed effect scheduled to apply later in the game flow.
 * <p>
 * This is a data holder; scheduling and execution are handled by the game engine
 * </p>
 * <ul>
 *   <li><b>scope</b>: where the effect applies (e.g., NEXT_BOSS, NEXT_CARD, SELF, MODULE)</li>
 *   <li><b>resourceType</b>/<b>operator</b>: string identifiers that should map to enums when executed</li>
 *   <li><b>expiresWhen</b>: when the effect expires (e.g., ON_USE, END_OF_PHASE, END_OF_SEMESTER)</li>
 * </ul>
 */
public class EffectDelayed {
    private String id;
    private String scope;      // NEXT_BOSS, NEXT_CARD, SELF, MODULE
    private ResourceType resourceType;
    private String operator;
    private int amount;
    private String expiresWhen; // ON_USE, END_OF_PHASE, END_OF_SEMESTER

    public EffectDelayed(String id, String scope, ResourceType resourceType, String operator, int amount, String expiresWhen) {
        this.id = id;
        this.scope = scope;
        this.resourceType = resourceType;
        this.operator = operator;
        this.amount = amount;
        this.expiresWhen = expiresWhen;
    }

}