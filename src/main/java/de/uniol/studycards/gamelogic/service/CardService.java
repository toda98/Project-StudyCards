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
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.util.List;
import java.util.Objects;
import java.util.Random;

public final class CardService {

    /** Prüft, ob alle Conditions erfüllt sind. */
    public boolean canPlay(PlayerCard card, GameContext ctx) {
        List<EffectCondition> conditions = card.getConditions();
        if (conditions == null || conditions.isEmpty()) return true;
        for (EffectCondition cond : conditions) {
            if (!cond.isSatisfied(ctx)) return false;
        }
        return true;
    }

    /** Vollständige PlayerCard-Pipeline (Sofort, Choice, Delayed, Trigger). */
    public void play(PlayerCard card, GameContext ctx, ModuleService moduleService) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(ctx, "GameContext missing");
        Player player = Objects.requireNonNull(ctx.getPlayer(), "ctx.getPlayer() missing");
        String playerId = Objects.requireNonNull(player.getPlayerId(), "playerId missing in Player/Context");

        if (!canPlay(card, ctx)) {
            System.out.println("Card " + card.getCardName() + " cannot be played (condition).");
            return;
        }

        // 1) Sofort-Effekte (vereinheitlicht)
        Effect[] immediate = card.getCardEffect();
        if (immediate != null) {
            for (Effect eff : immediate) {
                if (eff != null) applyImmediateEffect(eff, ctx, playerId, moduleService);
            }
        }

        // 2) Choice-Gruppen
        List<EffectChoiceGroup> groups = card.getChoiceGroups();
        if (groups != null && !groups.isEmpty()) {
            Random rng = (ctx.getRng() != null ? ctx.getRng() : new Random());
            for (EffectChoiceGroup g : groups) {
                try {
                    Effect chosen = g.pickRandomEffect(rng);
                    if (chosen != null) applyImmediateEffect(chosen, ctx, playerId, moduleService);
                } catch (IllegalStateException ex) {
                    System.out.println("[Warn] ChoiceGroup '" + g.getGroupId() + "' without valid options: " + ex.getMessage());
                }
            }
        }

        // 3) Delayed (TODO)
        List<EffectDelayed> delayed = card.getDelayedEffects();
        if (delayed != null && !delayed.isEmpty()) {
            for (EffectDelayed d : delayed) if (d != null) ctx.scheduleDelayedEffect(d); // TODO
        }

        // 4) Event-Trigger (TODO)
        List<EffectEventTrigger> triggers = card.getEventTriggers();
        if (triggers != null && !triggers.isEmpty()) {
            Random rng = (ctx.getRng() != null ? ctx.getRng() : new Random());
            for (EffectEventTrigger t : triggers) {
                if (t == null) continue;
                double roll = rng.nextDouble();
                if (roll <= t.getChance()) ctx.fireEvent(t); // TODO
            }
        }
    }

    public void playImmediateCardLike(Effect[] effects, GameContext ctx, String playerId, ModuleService moduleService) {
        if (effects == null) return;
        for (Effect eff : effects) {
            if (eff != null) applyImmediateEffect(eff, ctx, playerId, moduleService);
        }
    }

    // ---------- Private Helper ----------
    private void applyImmediateEffect(Effect eff, GameContext ctx, String playerId, ModuleService moduleService) {
        if (eff == null) return;

        switch (eff.getAffectedResourceType()) {
            case ENERGY, STRESS -> eff.applyEffect(ctx.getPlayer());

            case LEARN_PROGRESS -> {
                if (moduleService == null) {
                    System.out.println("[Info] ModuleService not initialized – skipping LEARN_PROGRESS.");
                    return;
                }
                int val = eff.getEffectValue();
                if (val == 0) return;

                // 1) prüfungsangemeldete & offene Module (Primärziel)
                List<String> registered = moduleService.listRegisteredModuleIds(playerId);
                if (registered != null && !registered.isEmpty()) {
                    int before = val;
                    int applied = moduleService.distributeLearningPoolRandom(playerId, ctx.getPlayer(), val, registered, ctx.getRng());
                    System.out.println("[Debug] LEARN_PROGRESS: distributed across exam-registered (open) modules: +"
                            + before + " --> applied = " + applied + " (Module = " + registered.size() + ")");
                    return;
                }

                // 2) Fallback: Fokus-Modul (früher 'aktiv')
                String moduleId = ctx.getActiveModuleId();
                if (moduleId != null) {
                    OperatorType op = (eff.getOperatorType() != null) ? eff.getOperatorType() : OperatorType.ADDITION;
                    moduleService.applyLearning(playerId, moduleId, ctx.getPlayer(), op, val);
                    System.out.println("[Debug] LEARN_PROGRESS: Fallback --> Fokus-Modul '" + moduleId + "': " + op + " " + val);
                    return;
                }

                System.out.println("[Info] LEARN_PROGRESS ignored: no modules registered for examination and no focus module (+" + val + ").");
            }

            default -> {
                System.out.println("[Info] Skipping non-player resource effect: " + eff.getAffectedResourceType());
            }
        }
    }
}
