package de.uniol.studycards.app;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import de.uniol.studycards.gamelogic.service.GameService;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceGroup;
import de.uniol.studycards.gamelogic.domain.effect.EffectChoiceOption;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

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
        var card = all.stream().filter(c -> "C_BOTH_002".equals(c.getCardId())).findFirst().orElse(null);
        if (card == null) {
            System.out.println("Testcard C_BOTH_002 not found.");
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
                .filter(c -> "C_BOTH_002".equals(c.getCardId()))
                .findFirst()
                .orElse(null);

        if (card == null) {
            System.out.println("Testcard C_BOTH_002 not found.");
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


    public static void methodChooseFieldOfStudy(GameService gameService) {
        List<FieldOfStudy> fos = gameService.getAllFieldOfStudy();
        if (fos.isEmpty()) {
            System.out.println("No field of study found.");
            return;
        }

        System.out.println("Verfügbare Studienfächer: ID : Studiengang");
        for (FieldOfStudy f : fos) {
            System.out.println(" - " + f.getFieldOfStudyId() + " : " + f.getFieldOfStudyName());
        }

        Player player = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 0),
                new ResourcePlayer(ResourceType.STRESS, 100, 0)
        );

        System.out.print("Bitte gib die ID eines Studienfachs ein: ");
        try (Scanner sc = new Scanner(System.in)) {
            String pick = sc.nextLine().trim();
            boolean ok = gameService.chooseFieldOfStudyById(player, pick);
            if (ok) {
                System.out.println("Gewählt: " + player.getFieldOfStudy());
            } else {
                System.out.println("Ungültige ID.");
            }
        }
    }

    public static void methodRateCharacteristics(GameService gameService, String playerId) {
        try {
            List<Characteristic> traits = gameService.getAllCharacteristics();
            if (traits.isEmpty()) {
                System.out.println("Keine Charaktereigenschaften gefunden.");
                return;
            }

            System.out.println("Bewerte Eigenschaften (0..3 Sterne, 0 = nicht gewählt):");
            try (Scanner sc = new Scanner(System.in)) {
                for (Characteristic t : traits) {
                    while (true) {
                        System.out.print(" - " + t.getCharacteristicName() + " (" + t.getCharacteristicId() + "): ");
                        String line = sc.nextLine().trim();
                        if (line.isEmpty()) line = "0";
                        try {
                            int stars = Integer.parseInt(line);
                            if (stars < 0 || stars > 3) {
                                System.out.println("Bitte 0..3 eingeben.");
                                continue;
                            }
                            gameService.setCharacteristicStarsInCache(playerId, t.getCharacteristicId(), stars);
                            break;
                        } catch (NumberFormatException ex) {
                            System.out.println("Ungültig, bitte Zahl 0..3.");
                        }
                    }
                }
            }

            System.out.println("Auswahl gespeichert (Cache): " + gameService.getCharacteristicStarsForPlayer(playerId));

            Map<String,Integer> preview = gameService.previewSkillDeltas(playerId);
            if (preview.isEmpty()) {
                System.out.println("Keine Skill-Änderungen (alle 0 oder keine Zuordnungen).");
            } else {
                System.out.println("Vorschau Skill-Deltas:");
                preview.forEach((skillId, delta) ->
                        System.out.println(" * " + skillId + " : " + (delta >= 0 ? "+" : "") + delta));
            }

        } catch (SQLException e) {
            System.err.println("DB-Fehler: " + e.getMessage());
        }
    }

    public static void methodApplyTraitStarsToPlayer(GameService gameService, String playerId) {
        try {
            Player player = new Player(
                    new ResourcePlayer(ResourceType.ENERGY, 10, 0),
                    new ResourcePlayer(ResourceType.STRESS, 100, 0)
            );

            List<Skill> allSkills = gameService.getAllSkills();
            player.setSkillSet(allSkills.toArray(new Skill[0]));

            Map<String,Integer> deltas = gameService.finalizeCharacteristicsAndApply(playerId, player);

            System.out.println("\nAngewandte Änderungen:");
            if (deltas.isEmpty()) {
                System.out.println(" (keine)");
            } else {
                for (Map.Entry<String,Integer> e : deltas.entrySet()) {
                    var s = player.getSkillById(e.getKey());
                    String name = (s != null ? s.getSkillName() : e.getKey());
                    System.out.println(" - " + name + " (" + e.getKey() + "): "
                            + (e.getValue() >= 0 ? "+" : "") + e.getValue()
                            + "  -> neuer Wert: " + (s != null ? s.getSkillCurrentValue() : "?"));
                }
            }
        } catch (SQLException e) {
            System.err.println("DB-Fehler: " + e.getMessage());
        }
    }

    public static void methodPreviewDeltasGrouped(GameService gameService, String playerId) {
        try {
            Map<String, Integer> deltas = gameService.previewSkillDeltas(playerId);
            List<Skill> allSkills = gameService.getAllSkills();

            Map<SkillType, List<Skill>> grouped = new java.util.EnumMap<>(SkillType.class);
            for (Skill s : allSkills) {
                grouped.computeIfAbsent(s.getType(), k -> new java.util.ArrayList<>()).add(s);
            }

            for (SkillType type : SkillType.values()) {
                System.out.println("\n=== " + type + " ===");
                List<Skill> skills = grouped.getOrDefault(type, java.util.List.of());
                if (skills.isEmpty()) {
                    System.out.println("(keine Skills vorhanden)");
                    continue;
                }

                skills.sort(java.util.Comparator.comparing(Skill::getSkillName));

                System.out.printf("%-28s | %6s | %6s%n", "Skill", "Delta", "Neu?");
                System.out.println("------------------------------+--------+------");
                for (Skill s : skills) {
                    int delta = deltas.getOrDefault(s.getSkillId(), 0);
                    System.out.printf("%-28s | %+6d |   n/a%n", s.getSkillName(), delta);
                }
            }
        } catch (java.sql.SQLException e) {
            System.err.println("DB-Fehler: " + e.getMessage());
        }
    }

}
