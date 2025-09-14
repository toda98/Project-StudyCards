package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceGroup;
import de.uniol.studycards.gamelogic.domain.effect.EffectCondition;
import de.uniol.studycards.gamelogic.domain.effect.EffectDelayed;
import de.uniol.studycards.gamelogic.domain.effect.EffectEventTrigger;
import de.uniol.studycards.gamelogic.domain.player.Player;

import java.util.List;
import java.util.Objects;
import java.util.Random;

public final class CardService {

    /** Prüft, ob alle Conditions erfüllt sind. */
    public boolean canPlay(PlayerCard card, GameContext ctx) {
        List<EffectCondition> conditions = card.getConditions();
        if (conditions == null || conditions.isEmpty()) return true;

        for (EffectCondition cond : conditions) {
            if (!cond.isSatisfied(ctx)) {
                return false;
            }
        }
        return true;
    }

    public void play(PlayerCard card, GameContext ctx, ModuleService moduleService) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(ctx, "GameContext fehlt");
        Player player = Objects.requireNonNull(ctx.getPlayer(), "ctx.getPlayer() fehlt");
        String playerId = Objects.requireNonNull(player.getPlayerId(), "playerId fehlt im Player/Context");

        if (!canPlay(card, ctx)) {
            System.out.println("Karte " + card.getCardName() + " kann nicht gespielt werden (Bedingung).");
            return;
        }

        // Immediate Effects
        Effect[] immediate = card.getCardEffect();
        if (immediate != null) {
            for (Effect eff : immediate) {
                if (eff != null) applyIfPlayerEffect(eff, ctx, playerId, moduleService);
            }
        }

        // Choice-Groups
        List<EffectChoiceGroup> groups = card.getChoiceGroups();
        if (groups != null && !groups.isEmpty()) {
            for (EffectChoiceGroup g : groups) {
                Effect chosen = null;
                try {
                    Random rng = (ctx.getRng() != null ? ctx.getRng() : new Random());
                    chosen = g.pickRandomEffect(rng);
                } catch (IllegalStateException ex) {
                    System.out.println("[Warn] ChoiceGroup '" + g.getGroupId() + "' ohne valide Optionen: " + ex.getMessage());
                }
                if (chosen != null) applyIfPlayerEffect(chosen, ctx, playerId, moduleService);
            }
        }

        // Delayed Effects
        List<EffectDelayed> delayed = card.getDelayedEffects();
        if (delayed != null && !delayed.isEmpty()) {
            for (EffectDelayed d : delayed) {
                if (d != null) ctx.scheduleDelayedEffect(d);
            }
        }

        // Event-Trigger
        List<EffectEventTrigger> triggers = card.getEventTriggers();
        if (triggers != null && !triggers.isEmpty()) {
            Random rng = (ctx.getRng() != null ? ctx.getRng() : new Random());
            for (EffectEventTrigger t : triggers) {
                if (t == null) continue;
                double roll = rng.nextDouble();
                if (roll <= t.getChance()) {
                    ctx.fireEvent(t);
                }
            }
        }
    }


    private void applyIfPlayerEffect(Effect eff, GameContext ctx, String playerId, ModuleService moduleService) {
        if (eff == null) return;

        switch (eff.getAffectedResourceType()) {
            case ENERGY, STRESS -> eff.applyEffect(ctx.getPlayer());

            case LEARN_PROGRESS -> {
                if (moduleService == null) {
                    System.out.println("[Info] ModuleService not initialized – skipping LEARN_PROGRESS.");
                    return;
                }
                String moduleId = ctx.getActiveModuleId();
                if (moduleId == null) {
                    System.out.println("[Info] LEARN_PROGRESS ohne aktives Modul ignoriert.");
                    return;
                }
                int val = eff.getEffectValue();
                OperatorType op = (eff.getOperatorType() != null) ? eff.getOperatorType() : OperatorType.ADDITION;
                moduleService.applyLearning(playerId, moduleId, ctx.getPlayer(), op, val);
            }

            default -> {
                System.out.println("[Info] Skipping non-player resource effect: " + eff.getAffectedResourceType());
            }
        }
    }
}
