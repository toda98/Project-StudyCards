package de.uniol.studycards.gamelogic.domain.effect;

import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

public class Effect {
    private final ResourceType affectedResourceType;
    private final OperatorType operatorType;
    private final int effectValue;

    private EffectTarget effectTarget;

    public Effect(ResourceType affectedResourceType, OperatorType operatorType, int effectValue) {
        this.affectedResourceType = affectedResourceType;
        this.operatorType = operatorType;
        this.effectValue = effectValue;
    }

    public void applyEffect(Player player) {
        player.applyToCurrentRessource(affectedResourceType, operatorType, effectValue);
        //System.out.println("Invalid resource type: " + affectedResourceType);

    }

    // Getter & Setter
    public ResourceType getAffectedResourceType() { return affectedResourceType; }
    public OperatorType getOperatorType() { return operatorType; }
    public int getEffectValue() { return effectValue; }

    public EffectTarget getEffectTarget() { return effectTarget; }
    public void setEffectTarget(EffectTarget effectTarget) { this.effectTarget = effectTarget; }

}
