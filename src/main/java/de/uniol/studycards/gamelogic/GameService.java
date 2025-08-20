package de.uniol.studycards.gamelogic;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.cache.CardCache;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.card.deck.DeckBuilder;
import de.uniol.studycards.gamelogic.domain.effect.*;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.sql.SQLException;
import java.util.List;

public class GameService implements InterfaceGameService {
    private final DataRepository repo;
    private CardCache cardCache;
    private List<FieldOfStudy> fieldOfStudyList;

    public GameService(DataRepository repo) {
        this.repo = repo;
        initCache();
    }

    private void initCache() {
        try {
            List<PlayerCard> all = repo.loadAllPlayerCards();
            this.cardCache = new CardCache(all);

            this.fieldOfStudyList = repo.loadAllFieldOfStudy();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to load data", e);
        }
    }

    public Deck buildDeckForPhase(CardPhaseType phase, long seed, int deckSize, int handSize, int maxEnergy, boolean allowDuplicates) {
        List<PlayerCard> pool = cardCache.getByPhase(phase);

        return new DeckBuilder(pool, seed)
                .limit(deckSize)
                .allowDuplicates(allowDuplicates)
                .handSize(handSize)
                .buildShuffled();
    }

    public void playCard(PlayerCard card, GameContext ctx) {
        for (EffectCondition cond : card.getConditions()) {
         if (!cond.isSatisfied(ctx)) {
             System.out.println("Karte " + card.getCardName() + " kann nicht gespielt werden (Bedingung).");
             return;
         }
        }

        // deactivated, because no module logic with learn progress
//        if (card.getChoiceGroups() != null) {
//            for (EffectChoiceGroup group : card.getChoiceGroups()) {
//                Effect chosen = group.pickRandomEffect(ctx.getRng());
//                if (chosen != null) {
//                    chosen.applyEffect(ctx.getPlayer());
//                }
//            }
//        }

        // without learn progress --> delete later
        if (card.getChoiceGroups() != null) {
            for (EffectChoiceGroup group : card.getChoiceGroups()) {
                Effect chosen = group.pickRandomEffect(ctx.getRng());
                applyIfPlayerEffect(chosen, ctx); // <= statt chosen.applyEffect(player)
            }
        }

        // deactivated, because no module logic with learn progress
//        if (card.getCardEffect() != null) {
//            for (Effect eff : card.getCardEffect()) {
//                eff.applyEffect(ctx.getPlayer());
//            }
//        }

        // without learn progress --> delete later
        if (card.getCardEffect() != null) {
            for (Effect eff : card.getCardEffect()) {
                applyIfPlayerEffect(eff, ctx);
            }
        }


        for (EffectDelayed d : card.getDelayedEffects()) ctx.scheduleDelayedEffect(d);

        for (EffectEventTrigger trig : card.getEventTriggers()) {
            if (ctx.getRng().nextDouble() <= trig.getChance()) ctx.fireEvent(trig);
        }
    }

    // Only for now, because module logic with learn progress is not implemented
    private void applyIfPlayerEffect(Effect eff, GameContext ctx) {
        if (eff == null) return;
        ResourceType rt = eff.getAffectedResourceType();
        if (rt == ResourceType.ENERGY || rt == ResourceType.STRESS) {
            eff.applyEffect(ctx.getPlayer());
        } else {
            System.out.println("[Info] Skipping non-player resource effect: " + rt
                    + " (card effect deferred until module system exists)");
        }
    }

    public boolean chooseFieldOfStudyById(Player player, String fieldId) {
        if (player == null || fieldId == null) return false;
        if (fieldOfStudyList == null) return false;

        FieldOfStudy selected = fieldOfStudyList.stream()
                .filter(fos -> fos.getFieldOfStudyId().equals(fieldId))
                .findFirst()
                .orElse(null);
        if (selected == null) return false;

        player.setFieldOfStudy(selected);
        return true;
    }


    // Getter & Setter
    public List<PlayerCard> getAllPlayerCards() {
        return cardCache.getAllPlayerCards();
    }

    public List<PlayerCard> getPlayerCardsForPhase(CardPhaseType phase) {
        return cardCache.getByPhase(phase);
    }

    public List<FieldOfStudy> getAllFieldOfStudy() {
        return fieldOfStudyList == null ? List.of() : List.copyOf(fieldOfStudyList);
    }
}