package de.uniol.studycards.app;

import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.common.OperatorType;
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
import java.util.*;

public class ConsoleTestMethods {

    // Merkt sich die zuletzt gewählte Studiengang-ID für Folgemethoden
    private static String SELECTED_FIELD_ID = null;

    // Ein gemeinsamer Scanner für alle Methoden. NIEMALS schließen.
    private static final Scanner IN = new Scanner(System.in);

    private static String prompt(String message) {
        System.out.print(message);
        if (!IN.hasNextLine()) throw new IllegalStateException("Keine Konsoleneingabe verfügbar");
        return IN.nextLine().trim();
    }

    private static int promptIntInRange(String message, int min, int max) {
        while (true) {
            System.out.print(message);
            if (!IN.hasNextLine()) throw new IllegalStateException("Keine Konsoleneingabe verfügbar");
            String s = IN.nextLine().trim();
            if (s.isEmpty()) s = "0";
            try {
                int v = Integer.parseInt(s);
                if (v < min || v > max) {
                    System.out.println("Bitte eine Zahl zwischen " + min + " und " + max + " eingeben.");
                    continue;
                }
                return v;
            } catch (NumberFormatException ex) {
                System.out.println("Ungültig, bitte eine Ganzzahl eingeben.");
            }
        }
    }

    public static void methodShowGameParameters(GameService gameService) {
        try {
            GameParameters params = gameService.getGameParameters();
            if (params == null) {
                System.out.println("Keine GameParameters geladen.");
                return;
            }

            System.out.println("=== Aktuelle GameParameters ===");
            System.out.println("playerMaxHandCards            = " + params.getPlayerMaxHandCards());
            System.out.println("bossMaxActiveCards            = " + params.getBossMaxActiveCards());
            System.out.println("eventcardActiveLimit          = " + params.getEventcardActiveLimit());
            System.out.println("eventGlobalActiveLimit        = " + params.getEventGlobalActiveLimit());
            System.out.println("playerCardEffectMultiplier    = " + params.getPlayerCardEffectMultiplier());
            System.out.println("bossCardEffectMultiplier      = " + params.getBossCardEffectMultiplier());
            System.out.println("eventCardEffectMultiplier     = " + params.getEventCardEffectMultiplier());
            System.out.println("moduleLearningDiffMultiplier  = " + params.getModuleLearningDifficultyMultiplier());
            System.out.println("deckPlayerSize                = " + params.getDeckPlayerSize());
            System.out.println("eventSpawnProbability         = " + params.getEventSpawnProbability());
            System.out.println("playerStartEnergy             = " + params.getPlayerStartEnergy());
            System.out.println("playerStressLimit             = " + params.getPlayerStressLimit());
            System.out.println("playerEnergyPerTurn           = " + params.getPlayerEnergyPerTurn());
            System.out.println("playerStressIncreaseRate      = " + params.getPlayerStressIncreaseRate());
            System.out.println("phaseLectureRounds            = " + params.getPhaseLectureRounds());
            System.out.println("phaseExamRounds               = " + params.getPhaseExamRounds());
            System.out.println("phaseLectureFreeRounds        = " + params.getPhaseLectureFreeRounds());
            System.out.println("phaseRetakeExamRounds         = " + params.getPhaseRetakeExamRounds());
            System.out.println("phaseTurnsPerRound            = " + params.getPhaseTurnsPerRound());

        } catch (Exception e) {
            System.err.println("Fehler beim Laden der GameParameters: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodBuildDeckWithParams(GameService gameService) {
        Deck deck = gameService.buildDeckForPhase(CardPhaseType.LECTURE, 42L);
        System.out.println("Deck gebaut (params): size = " + deck.size()
                + ", handSize = " + deck.getHandSize());
        System.out.println("Gezogene Hand:");
        deck.drawHand().forEach(c -> System.out.println(" - " + c.getCardName()));
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodCreatePlayerWithParams(GameService gameService) {
        var p = gameService.createDefaultPlayerFromParams();
        System.out.println("Player init gemäß GameParameters:");
        System.out.println("  ENERGY: current = " + p.get(ResourceType.ENERGY).getCurrent()
                + " / max = " + p.get(ResourceType.ENERGY).getMax());
        System.out.println("  STRESS: current = " + p.get(ResourceType.STRESS).getCurrent()
                + " / max = " + p.get(ResourceType.STRESS).getMax());
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodAllPlayerCards(GameService gameService) {
        List<PlayerCard> allCards = gameService.getAllPlayerCards();
        System.out.println("Loaded ALL player cards: " + allCards.size());
        for (PlayerCard pc : allCards) {
            int choiceGroupCount = (pc.getChoiceGroups() == null ? 0 : pc.getChoiceGroups().size());
            int choiceOptionCount = 0;

            if (pc.getChoiceGroups() != null) {
                for (EffectChoiceGroup g : pc.getChoiceGroups()) {

                        choiceOptionCount += g.getOptions().size();

                }
            }

            int delayedCount = (pc.getDelayedEffects() == null ? 0 : pc.getDelayedEffects().size());
            int triggerCount = (pc.getEventTriggers() == null ? 0 : pc.getEventTriggers().size());
            int conditionCount = (pc.getConditions() == null ? 0 : pc.getConditions().size());

            System.out.println(
                    pc.getCardId() + " | " + pc.getCardName()
                            + " | phase=" + Arrays.toString(pc.getCardPhaseType())
                            + " | energy=" + pc.getEnergyConsumption()
                            + " | effects=" + (pc.getCardEffect() == null ? 0 : pc.getCardEffect().length)
                            + " | choiceGroups=" + choiceGroupCount
                            + " | choiceOptions=" + choiceOptionCount
                            + " | delayedEffects=" + delayedCount
                            + " | eventTriggers=" + triggerCount
            );
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodBuiildDeck(GameService gameService) {
        Deck deck = gameService.buildDeckForPhase(CardPhaseType.LECTURE, 42L);
        System.out.println("Deck gebaut mit " + deck.size() + " Karten");
        System.out.println("Handgröße: " + deck.getHandSize());

        List<PlayerCard> hand = deck.drawHand();
        System.out.println("Gezogene Handkarten:");
        hand.forEach(c -> System.out.println(" - " + c.getCardName()));
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodDebugDeckPool(GameService gameService) {
        var params = gameService.getGameParameters();
        var pool = gameService.getAllPlayerCards().stream()
                .filter(c -> Arrays.asList(c.getCardPhaseType()).contains(CardPhaseType.LECTURE))
                .toList();

        System.out.println("Please note that there is currently not enough player cards in this game");
        System.out.println("Deck-Param deck_player_size = " + params.getDeckPlayerSize());
        System.out.println("Pool (LECTURE) Größe        = " + pool.size());

        long distinctIds = pool.stream().map(PlayerCard::getCardId).distinct().count();
        System.out.println("Davon unterschiedliche IDs  = " + distinctIds);
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodTestChoiceGroup(GameService gameService) {
        List<PlayerCard> all = gameService.getAllPlayerCards();
        PlayerCard card = all.stream().filter(c -> "C_BOTH_002".equals(c.getCardId())).findFirst().orElse(null);
        if (card == null) {
            System.out.println("Testcard C_BOTH_002 not found.");
            return;
        }
        System.out.println("Teste ChoiceGroup für: " + card.getCardName());

        ResourcePlayer energy = new ResourcePlayer(ResourceType.ENERGY, 10, 0);
        ResourcePlayer stress = new ResourcePlayer(ResourceType.STRESS, 100, 0);
        Player player = new Player(energy, stress);

        // used currentTime for random distribution
        GameContext ctx = new GameContext(player, System.currentTimeMillis());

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

        System.out.println("Ergebnis über 5 Versuche: ENERGY +1 = " + energyHits + " | STRESS +1 = " + stressHits);
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodDebugChoiceGroups(GameService gameService) {
        List<PlayerCard> all = gameService.getAllPlayerCards();
        PlayerCard card = all.stream()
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
        System.out.println("\n========================================================================================================");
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

        // Lokaler Player NUR für die Auswahl/Anzeige (wird nicht global weitergereicht)
        Player player = new Player(
                new ResourcePlayer(ResourceType.ENERGY, 10, 0),
                new ResourcePlayer(ResourceType.STRESS, 100, 0)
        );

        String pick = prompt("Bitte gib die ID eines Studienfachs ein: ");
        boolean ok = gameService.chooseFieldOfStudyById(player, pick);
        if (ok) {
            System.out.println("Gewählt: " + player.getFieldOfStudy());
            // Feld speichern, damit andere Methoden filtern können:
            SELECTED_FIELD_ID = player.getFieldOfStudy().getFieldOfStudyId();
        } else {
            System.out.println("Ungültige ID.");
        }

        System.out.println("\n========================================================================================================\n");
    }

    public static void methodRateCharacteristics(GameService gameService, String playerId) {
        try {
            List<Characteristic> traits = gameService.getAllCharacteristics();
            if (traits.isEmpty()) {
                System.out.println("Keine Charaktereigenschaften gefunden.");
                return;
            }

            System.out.println("Bewerte Eigenschaften (0..3 Sterne, 0 = nicht gewählt):");
            for (Characteristic t : traits) {
                String msg = " - " + t.getCharacteristicName() + " (" + t.getCharacteristicId() + "): ";
                int stars = promptIntInRange(msg, 0, 3);
                gameService.setCharacteristicStarsInCache(playerId, t.getCharacteristicId(), stars);
            }

            System.out.println("\nAuswahl gespeichert (Cache): " + gameService.getCharacteristicStarsForPlayer(playerId));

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
        System.out.println("\n========================================================================================================");
    }

    public static void methodApplyTraitStarsToPlayer(GameService gameService, String playerId) {
        try {
            Player player = new Player(
                    new ResourcePlayer(ResourceType.ENERGY, 10, 0),
                    new ResourcePlayer(ResourceType.STRESS, 100, 0)
            );

            // 1) Deltas vorab berechnen (nur Vorschau, noch nichts angewendet)
            Map<String,Integer> previewDeltas = gameService.previewSkillDeltas(playerId);

            // 2) Gefilterte Skills laden (fachspezifisch + interdisziplinär) oder Fallback alle
            List<Skill> skills;
            if (SELECTED_FIELD_ID != null && !SELECTED_FIELD_ID.isBlank()) {
                skills = gameService.getSkillsForFieldOfStudyIncludingInterdisciplinary(SELECTED_FIELD_ID);
            } else {
                skills = gameService.getAllSkills(); // Fallback ohne Studiengang
            }

            // 3) Fehlende Skills aus den Deltas nachziehen
            skills = ensureSkillsForDeltas(gameService, skills, previewDeltas);

            // 4) Dem Player setzen
            player.setSkillSet(skills.toArray(new Skill[0]));

            // 5) Anwenden (berechnet Deltas intern erneut, ist ok und robust)
            Map<String,Integer> applied = gameService.finalizeCharacteristicsAndApply(playerId, player);

            System.out.println("\nAngewandte Änderungen:");
            if (applied.isEmpty()) {
                System.out.println(" (keine)");
            } else {
                for (Map.Entry<String,Integer> e : applied.entrySet()) {
                    Skill s = player.getSkillById(e.getKey());
                    String name = (s != null ? s.getSkillName() : e.getKey());
                    System.out.println(" - " + name + " (" + e.getKey() + "): "
                            + (e.getValue() >= 0 ? "+" : "") + e.getValue()
                            + "  -> neuer Wert: " + (s != null ? s.getSkillCurrentValue() : "?"));
                }
            }
        } catch (SQLException e) {
            System.err.println("DB-Fehler: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================");
    }

    private static List<Skill> ensureSkillsForDeltas(GameService gameService,
                                                     List<Skill> base,
                                                     Map<String,Integer> deltas) throws SQLException {
        if (deltas == null || deltas.isEmpty()) return base;

        Map<String, Skill> baseById = new HashMap<>();
        for (Skill s : base) baseById.put(s.getSkillId(), s);

        // Einmal alle Skills laden und als Lookup nutzen
        List<Skill> all = gameService.getAllSkills();
        Map<String, Skill> allById = new HashMap<>();
        for (Skill s : all) allById.put(s.getSkillId(), s);

        List<Skill> expanded = new ArrayList<>(base);
        for (String skillId : deltas.keySet()) {
            if (!baseById.containsKey(skillId)) {
                Skill s = allById.get(skillId);
                if (s != null) {
                    expanded.add(s);
                } else {
                    System.out.println("[Warn] Delta verweist auf unbekannte Skill-ID: " + skillId);
                }
            }
        }
        return expanded;
    }

    public static void methodPreviewSkillsGrouped(GameService gameService, String playerId) {
        try {
            Map<String, Integer> deltas = gameService.previewSkillDeltas(playerId);

            // Skills abhängig vom gewählten Studiengang laden (fachspezifisch + interdisziplinär)
            List<Skill> allSkills;
            if (SELECTED_FIELD_ID != null && !SELECTED_FIELD_ID.isBlank()) {
                allSkills = gameService.getSkillsForFieldOfStudyIncludingInterdisciplinary(SELECTED_FIELD_ID);
            } else {
                allSkills = gameService.getAllSkills(); // Fallback
            }

            Map<SkillType, List<Skill>> grouped = new EnumMap<>(SkillType.class);
            for (Skill s : allSkills) {
                grouped.computeIfAbsent(s.getType(), k -> new ArrayList<>()).add(s);
            }

            for (SkillType type : SkillType.values()) {
                System.out.println("\n=== " + type + " ===");
                List<Skill> skills = grouped.getOrDefault(type, List.of());
                if (skills.isEmpty()) {
                    System.out.println("(keine Skills vorhanden)");
                    continue;
                }

                skills.sort(Comparator.comparing(Skill::getSkillName));

                System.out.printf("%-28s | %6s | %6s%n", "Skill", "Delta", "Neu?");
                System.out.println("------------------------------+--------+------");
                for (Skill s : skills) {
                    int delta = deltas.getOrDefault(s.getSkillId(), 0);
                    System.out.printf("%-28s | %+6d |   n/a%n", s.getSkillName(), delta);
                }
            }
        } catch (SQLException e) {
            System.err.println("DB-Fehler: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================");
    }

    public static void methodShowTraitSkillInfluences(GameService gameService) {
        try {
            // 1) Eigenschaften laden
            List<Characteristic> traits = gameService.getAllCharacteristics();
            if (traits.isEmpty()) {
                System.out.println("Keine Charaktereigenschaften gefunden.");
                return;
            }

            // 2) Skill-Namen + optionaler Studiengangsfilter vorbereiten (allowedSkillIds effektiv final!)
            final List<Skill> skillsForNames;
            final Set<String> allowedSkillIds;

            if (SELECTED_FIELD_ID != null && !SELECTED_FIELD_ID.isBlank()) {
                skillsForNames = gameService.getSkillsForFieldOfStudyIncludingInterdisciplinary(SELECTED_FIELD_ID);
                Set<String> tmp = new HashSet<>();
                for (Skill s : skillsForNames) tmp.add(s.getSkillId());
                allowedSkillIds = Collections.unmodifiableSet(tmp);

                System.out.println("Filter aktiv: Studiengang = " + SELECTED_FIELD_ID
                        + " (" + skillsForNames.size() + " relevante Skills)");
            } else {
                skillsForNames = gameService.getAllSkills();
                allowedSkillIds = null;
                System.out.println("Kein Studiengang-Filter aktiv (zeige alle Skills).");
            }

            Map<String, Skill> skillById = new HashMap<>();
            for (Skill s : skillsForNames) skillById.put(s.getSkillId(), s);

            System.out.println("\n=== Einfluss der Charaktereigenschaften auf Skills (aus Mapping) ===");

            // 3) Pro Eigenschaft die Regeln ausgeben
            for (Characteristic t : traits) {
                // IMMER mutable Kopie erzeugen, bevor wir filtern/sortieren:
                List<CharTraitSkillBonus> rules =
                        new ArrayList<>(gameService.getBonusesForCharacteristic(t.getCharacteristicId()));

                // Optional: auf Studiengangs-relevante Skill-IDs filtern
                if (allowedSkillIds != null && !rules.isEmpty()) {
                    rules.removeIf(r -> !allowedSkillIds.contains(r.skillId));
                }

                System.out.println("\n" + t.getCharacteristicName() + " (" + t.getCharacteristicId() + "):");
                if (rules.isEmpty()) {
                    System.out.println("  (keine Zuordnung" + (allowedSkillIds != null ? " im aktuellen Filter" : "") + ")");
                    continue;
                }

                // Sortierung nach Skillname (Fallback: ID)
                rules.sort((a, b) -> {
                    Skill sa = skillById.get(a.skillId);
                    Skill sb = skillById.get(b.skillId);
                    String na = (sa != null ? sa.getSkillName() : a.skillId);
                    String nb = (sb != null ? sb.getSkillName() : b.skillId);
                    return na.compareToIgnoreCase(nb);
                });

                for (CharTraitSkillBonus r : rules) {
                    Skill sk = skillById.get(r.skillId);
                    String skName = (sk != null ? sk.getSkillName() : r.skillId);

                    int min = r.valueMin;
                    int max = (r.valueMax != null ? r.valueMax : 3);
                    int per = r.perStar();

                    int oneStar = r.clamp(1);
                    int sample = oneStar * per;
                    if (r.operator == OperatorType.SUBTRACTION) {
                        sample = -sample;
                    }
                    boolean ignored = (r.operator == OperatorType.MULTIPLICATION
                            || r.operator == OperatorType.DIVISION);

                    System.out.printf("  - %-28s (%s): op=%s, stars[%d..%d], perStar=%d, sample@1★=%+d%s%n",
                            skName, r.skillId, r.operator.name(), min, max, per, sample,
                            ignored ? "  [Hinweis: Mult/Div wird aktuell nicht angewendet]" : "");
                }
            }
        } catch (java.sql.SQLException ex) {
            System.err.println("DB-Fehler: " + ex.getMessage());
        }
        System.out.println("\n========================================================================================================");
    }
}