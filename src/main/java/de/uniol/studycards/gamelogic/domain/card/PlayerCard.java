package de.uniol.studycards.gamelogic.domain.card;

import de.uniol.studycards.gamelogic.domain.effect.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete card type playable by the user.
 * Holds energy cost, immediate effects, optional choice groups,
 * pre-play conditions, delayed effects, and event triggers.
 * Returned lists are unmodifiable views.
 */
public class PlayerCard extends Card {
    private int energyConsumption;
    private Effect[] cardEffect;

    private final List<EffectChoiceGroup> choiceGroups = new ArrayList<>();
    private final List<EffectCondition> conditions = new ArrayList<>();
    private final List<EffectDelayed> delayedEffects = new ArrayList<>();
    private final List<EffectEventTrigger> eventTriggers = new ArrayList<>();
    private final List<EffectMeta> effectMetas = new ArrayList<>();

    public void addChoiceGroup(EffectChoiceGroup group) {
        if (group != null) choiceGroups.add(group);
    }
    public List<EffectChoiceGroup> getChoiceGroups() {
        return Collections.unmodifiableList(choiceGroups);
    }

    public void addCondition(EffectCondition c) { if (c != null) conditions.add(c); }
    public List<EffectCondition> getConditions() { return Collections.unmodifiableList(conditions); }

    public void addDelayedEffect(EffectDelayed d) { if (d != null) delayedEffects.add(d); }
    public List<EffectDelayed> getDelayedEffects() { return Collections.unmodifiableList(delayedEffects); }

    public void addEventTrigger(EffectEventTrigger t) { if (t != null) eventTriggers.add(t); }
    public List<EffectEventTrigger> getEventTriggers() { return Collections.unmodifiableList(eventTriggers); }

    public void addMetaEffect(EffectMeta m) { if (m != null) effectMetas.add(m); }
    public List<EffectMeta> getMetaEffects() { return Collections.unmodifiableList(effectMetas); }


    // ---------- Getter & Setter ----------
    public int getEnergyConsumption() { return energyConsumption; }
    public void setEnergyConsumption(int energyConsumption) { this.energyConsumption = energyConsumption; }

    public Effect[] getCardEffect() { return cardEffect; }
    public void setCardEffect(Effect[] cardEffect) { this.cardEffect = cardEffect; }
}
