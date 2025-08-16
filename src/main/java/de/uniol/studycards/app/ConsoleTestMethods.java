package de.uniol.studycards.app;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.GameService;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceGroup;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceOption;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.util.List;

public class ConsoleTestMethods {

    public static void methodAllPlayerCards(GameService gameService) {
        List<PlayerCard> allCards = gameService.getAllPlayerCards();
        System.out.println("Loaded ALL player cards: " + allCards.size());
        for (PlayerCard pc : allCards) {

            int choiceGroupCount = (pc.getChoiceGroups() == null ? 0 : pc.getChoiceGroups().size());
            int choiceOptionCount = 0;
            if (pc.getChoiceGroups() != null) {
                for (var g : pc.getChoiceGroups()) {
                    if (g != null && g.getOptions() != null) {
                        choiceOptionCount += g.getOptions().size();
                    }
                }
            }

            // Placeholder for delayedCount, triggerCount and conditionCount
            int delayedCount = (pc.getDelayedEffects() == null ? 0 : pc.getDelayedEffects().size());
            int triggerCount = (pc.getEventTriggers() == null ? 0 : pc.getEventTriggers().size());
            int conditionCount = (pc.getConditions() == null ? 0 : pc.getConditions().size());

            System.out.println(
                    pc.getCardId() + " | " + pc.getCardName()
                            + " | phase=" + java.util.Arrays.toString(pc.getCardPhaseType())
                            + " | energy=" + pc.getEnergyConsumption()
                            + " | effects=" + (pc.getCardEffect() == null ? 0 : pc.getCardEffect().length)
                            + " | choiceGroups=" + choiceGroupCount
                            + " | choiceOptions=" + choiceOptionCount
                            + " | delayedEffects=" + delayedCount
                            + " | eventTriggers=" + triggerCount
            );
        }
    }

    public static void methodBuiildDeck(GameService gameService) {
        Deck deck = gameService.buildDeckForPhase(CardPhaseType.LECTURE, 42L, 20, 6, 2, false);

        System.out.println("Deck gebaut mit " + deck.size() + " Karten");
        System.out.println("Handgröße: " + deck.getHandSize());

        List<PlayerCard> hand = deck.drawHand();
        System.out.println("Gezogene Handkarten:");
        hand.forEach(c -> System.out.println(" - " + c.getCardName()));
    }

    public static void methodTestChoiceGroup(GameService gameService) {
        var all = gameService.getAllPlayerCards();
        var card = all.stream().filter(c -> "c_both_002".equals(c.getCardId())).findFirst().orElse(null);
        if (card == null) {
            System.out.println("Testkarte c_both_002 nicht gefunden.");
            return;
        }
        System.out.println("Teste ChoiceGroup für: " + card.getCardName());

        ResourcePlayer energy = new ResourcePlayer(ResourceType.ENERGY, 10, 0);
        ResourcePlayer stress = new ResourcePlayer(ResourceType.STRESS, 100, 0);
        Player player = new Player(energy, stress);
//      GameContext ctx = new GameContext(player, 1234L); // For same results
        GameContext ctx = new GameContext(player, System.currentTimeMillis()); // For different results

        int energyHits = 0;
        int stressHits = 0;

        for (int i = 0; i < 5; i++) {
            int eBefore = player.get(ResourceType.ENERGY).getCurrent();
            int sBefore = player.get(ResourceType.STRESS).getCurrent();

            gameService.playCard(card, ctx);

            int eAfter = player.get(ResourceType.ENERGY).getCurrent();
            int sAfter = player.get(ResourceType.STRESS).getCurrent();

            if (eAfter > eBefore) energyHits++;
            if (sAfter > sBefore) stressHits++;

            player.get(ResourceType.ENERGY).setCurrent(0);
            player.get(ResourceType.STRESS).setCurrent(0);
        }

        System.out.println("Ergebnis über 1000 Versuche: ENERGY +1 = " + energyHits + " | STRESS +1 = " + stressHits);
    }

    public static void methodDebugChoiceGroups(GameService gameService) {
        var all = gameService.getAllPlayerCards();
        var card = all.stream()
                .filter(c -> "c_both_002".equals(c.getCardId()))
                .findFirst()
                .orElse(null);

        if (card == null) {
            System.out.println("Testkarte c_both_002 nicht gefunden.");
            return;
        }

        System.out.println("ChoiceGroups für: " + card.getCardName());

        for (EffectChoiceGroup group : card.getChoiceGroups()) {
            System.out.println("  Gruppe: " + group.getGroupId() + " (pickMode=" + group.getPickMode() + ")");
            for (EffectChoiceOption opt : group.getOptions()) {
                System.out.println("    Option: " + opt.getOptionId() +
                        " | probability=" + opt.getProbability() +
                        " | effect=" + opt.getEffect().getAffectedResourceType() +
                        " " + opt.getEffect().getOperatorType() +
                        " " + opt.getEffect().getEffectValue());
            }
        }
    }

}
