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

        applyMultipleImmediateEffects(card.getCardEffect(), ctx, playerId, moduleService);
        processChoiceGroups(card.getChoiceGroups(), ctx, playerId, moduleService);
        scheduleDelayed(card.getDelayedEffects(), ctx);
        processTriggers(card.getEventTriggers(), ctx);
    }

    public void playImmediateCardLike(Effect[] effects, GameContext ctx, String playerId, ModuleService moduleService) {
        applyMultipleImmediateEffects(effects, ctx, playerId, moduleService);
    }


    // ---------- Private Helper ----------
    private void applyMultipleImmediateEffects(Effect[] effects, GameContext ctx, String playerId, ModuleService moduleService) {
        if (effects == null) return;
        for (Effect eff : effects) {
            if (eff != null) applySingleImmediateEffect(eff, ctx, playerId, moduleService);
        }
    }

    private void applySingleImmediateEffect(Effect eff, GameContext ctx, String playerId, ModuleService moduleService) {
        if (eff == null) return;

        switch (eff.getAffectedResourceType()) {
            case ENERGY, STRESS -> eff.applyEffect(ctx.getPlayer());

            case LEARN_PROGRESS -> {
                // Lernfortschritt NICHT sofort verteilen – erst Turn-weit sammeln.
                OperatorType op = (eff.getOperatorType() != null) ? eff.getOperatorType() : OperatorType.ADDITION;
                int val = eff.getEffectValue();
                if (val != 0) {
                    ctx.applyLearnProgressEffect(op, val);
                    System.out.println("[Trace] LEARN_PROGRESS accumulate: " + op + " " + val);
                }
            }

            default -> {
                System.out.println("[Info] Skipping non-player resource effect: " + eff.getAffectedResourceType());
            }
        }
    }

    private void processChoiceGroups(List<EffectChoiceGroup> groups, GameContext ctx, String playerId, ModuleService moduleService) {
        if (groups == null || groups.isEmpty()) return;
        Random r = rng(ctx);
        for (EffectChoiceGroup g : groups) {
            try {
                Effect chosen = g.pickRandomEffect(r);
                if (chosen != null) applySingleImmediateEffect(chosen, ctx, playerId, moduleService);
            } catch (IllegalStateException ex) {
                System.out.println("[Warn] ChoiceGroup '" + g.getGroupId() + "' without valid options: " + ex.getMessage());
            }
        }
    }

    private void scheduleDelayed(List<EffectDelayed> delayed, GameContext ctx) {
        if (delayed == null || delayed.isEmpty()) return;
        for (EffectDelayed d : delayed) if (d != null) ctx.scheduleDelayedEffect(d); // TODO
    }

    private void processTriggers(List<EffectEventTrigger> triggers, GameContext ctx) {
        if (triggers == null || triggers.isEmpty()) return;
        Random r = rng(ctx);
        for (EffectEventTrigger t : triggers) {
            if (t == null) continue;
            if (r.nextDouble() <= t.getChance()) ctx.fireEvent(t); // TODO
        }
    }

    private Random rng(GameContext ctx) {
        return (ctx.getRng() != null ? ctx.getRng() : new Random());
    }
}
