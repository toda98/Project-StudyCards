package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.LearnSource;
import de.uniol.studycards.gamelogic.common.EffectText;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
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

/**
 * Applies card effects in the game: validates play conditions, executes immediate effects,
 * resolves random choice groups, schedules delayed effects, and fires event triggers.
 * Stateless utility; relies on {@link GameContext} for state and RNG.
 */
public final class CardService {

    public boolean canPlay(PlayerCard card, GameContext ctx) {
        List<EffectCondition> conditions = card.getConditions();
        if (conditions == null || conditions.isEmpty()) return true;
        for (EffectCondition cond : conditions) {
            if (!cond.isSatisfied(ctx)) return false;
        }
        return true;
    }

    public void play(PlayerCard card, GameContext ctx, ModuleService moduleService, LearnSource src) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(ctx, "GameContext missing");
        Player player = Objects.requireNonNull(ctx.getPlayer(), "ctx.getPlayer() missing");
        String playerId = Objects.requireNonNull(player.getPlayerId(), "playerId missing in Player/Context");

        if (!canPlay(card, ctx)) {
            System.out.println("Card " + card.getCardName() + " cannot be played (condition).");
            return;
        }

        applyMultipleImmediateEffects(card.getCardEffect(), ctx, playerId, moduleService, src);
        processChoiceGroups(card.getChoiceGroups(), ctx, playerId, moduleService, src, card.getCardId(), card.getCardName());
        scheduleDelayed(card.getDelayedEffects(), ctx);
        processTriggers(card.getEventTriggers(), ctx);
    }

    // TODO Rename Method
    public void playImmediateCardLike(BossCard card, GameContext ctx, String playerId, ModuleService moduleService, LearnSource src) {
        applyMultipleImmediateEffects(card.getCardEffect(), ctx, playerId, moduleService, src);
        processChoiceGroups(card.getChoiceGroups(), ctx, playerId, moduleService, src, card.getCardId(), card.getCardName());
        scheduleDelayed(card.getDelayedEffects(), ctx);
        processTriggers(card.getEventTriggers(), ctx);
    }


    // ---------- Private Methods ----------
    private void applyMultipleImmediateEffects(Effect[] effects, GameContext ctx, String playerId, ModuleService moduleService, LearnSource src) {
        if (effects == null) return;
        for (Effect eff : effects) {
            if (eff != null) applySingleImmediateEffect(eff, ctx, playerId, moduleService, src);
        }
    }

    private void applySingleImmediateEffect(Effect eff, GameContext ctx, String playerId, ModuleService moduleService, LearnSource src) {
        if (eff == null) return;

        switch (eff.getAffectedResourceType()) {
            case STRESS -> eff.applyEffect(ctx.getPlayer());

            case ENERGY -> {
                OperatorType op = (eff.getOperatorType() != null) ? eff.getOperatorType() : OperatorType.ADDITION;
                int value = eff.getEffectValue();
                if (value == 0) break;

                int delta = switch (op) {
                    case ADDITION    ->  value;
                    case SUBTRACTION -> -value;
                    default -> 0;
                };
                if (delta != 0) {
                    ctx.applyTempEnergyMaxDeltaForOneTurn(delta);
                }
            }

            case LEARN_PROGRESS -> {
                // Lernfortschritt NICHT sofort verteilen – erst Turn-weit sammeln.
                OperatorType op = (eff.getOperatorType() != null) ? eff.getOperatorType() : OperatorType.ADDITION;
                int value = eff.getEffectValue();
                if (value != 0) {
                    ctx.applyLearnProgressEffect(op, value, src);
                }
            }

            default -> {
                System.out.println("[Info] Skipping non-player resource effect: " + eff.getAffectedResourceType());
            }
        }
    }

    private void processChoiceGroups(List<EffectChoiceGroup> groups, GameContext ctx, String playerId,
                                     ModuleService moduleService, LearnSource src, String cardId, String cardName) {
        if (groups == null || groups.isEmpty()) return;
        Random r = rng(ctx);
        boolean fromBoss = (src == LearnSource.BOSS);

        for (EffectChoiceGroup g : groups) {
            try {
                Effect chosen = g.pickRandomEffect(r);
                if (chosen != null) {
                    String picked = (chosen != null) ? EffectText.readableEffect(chosen) : "(kein Effekt)";
                    String msg = ((cardName != null && !cardName.isBlank()) ? cardName : cardId)
                            + " [" + g.getGroupId() + "]: " + picked;
                    ctx.addChoiceNote(fromBoss, msg);
                    applySingleImmediateEffect(chosen, ctx, playerId, moduleService, src);
                }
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
