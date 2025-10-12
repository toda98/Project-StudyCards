package de.uniol.studycards.app;

import de.uniol.studycards.datastorage.storage.CurriculumStorage;
import de.uniol.studycards.gamelogic.*;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumArea;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumModuleEntry;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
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
import de.uniol.studycards.gamelogic.service.ModuleService;

import java.sql.SQLException;
import java.util.*;

public class ConsoleTestMethods {

    // Merkt sich die zuletzt gewählte Studiengang-ID für Folgemethoden
    private static String SELECTED_FIELD_ID = null;
    private static Player CURRENT_PLAYER;
    private static String CURRENT_PLAYER_ID;

    // Ein gemeinsamer Scanner für alle Methoden
    private static final Scanner IN = new Scanner(System.in);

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
        Deck<PlayerCard> deck = gameService.buildPlayerCardDeckForRound(gameService.getCurrentContext(), 42L);
        System.out.println("Deck gebaut (params): size = " + deck.size()
                + ", handSize = " + deck.getHandSize());
        System.out.println("Gezogene Hand:");
        deck.drawHand().forEach(c -> System.out.println(" - " + c.getCardName()));
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodCreatePlayerWithParams(GameService gameService) {
        Player p = gameService.createDefaultPlayerFromParams();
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
                            + " | phase = " + Arrays.toString(pc.getCardPhaseType())
                            + " | energy = " + pc.getEnergyConsumption()
                            + " | effects = " + (pc.getCardEffect() == null ? 0 : pc.getCardEffect().length)
                            + " | choiceGroups = " + choiceGroupCount
                            + " | choiceOptions = " + choiceOptionCount
                            + " | delayedEffects = " + delayedCount
                            + " | eventTriggers = " + triggerCount
            );
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodAllBossCards(GameService gameService) {
        List<BossCard> allCards = gameService.getAllBossCards();
        System.out.println("Loaded ALL boss cards: " + allCards.size());
        for (BossCard bc : allCards) {
            int choiceGroupCount = (bc.getChoiceGroups() == null ? 0 : bc.getChoiceGroups().size());
            int choiceOptionCount = 0;

            if (bc.getChoiceGroups() != null) {
                for (EffectChoiceGroup g : bc.getChoiceGroups()) {
                    if (g != null && g.getOptions() != null) choiceOptionCount += g.getOptions().size();
                }
            }

            int delayedCount = (bc.getDelayedEffects() == null ? 0 : bc.getDelayedEffects().size());
            int triggerCount = (bc.getEventTriggers() == null ? 0 : bc.getEventTriggers().size());
            int conditionCount = (bc.getConditions() == null ? 0 : bc.getConditions().size());

            System.out.println(
                    bc.getCardId() + " | " + bc.getCardName()
                            + " | phase = " + Arrays.toString(bc.getCardPhaseType())
                            + " | effects = " + (bc.getCardEffect() == null ? 0 : bc.getCardEffect().length)
                            + " | choiceGroups = " + choiceGroupCount
                            + " | choiceOptions = " + choiceOptionCount
                            + " | delayedEffects = " + delayedCount
                            + " | eventTriggers = " + triggerCount
            );
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodBuildDeck(GameService gameService) {
        Deck<PlayerCard> deck = gameService.buildPlayerCardDeckForRound(gameService.getCurrentContext(), 42L);
        System.out.println("Deck gebaut mit " + deck.size() + " Karten");
        System.out.println("Handgröße: " + deck.getHandSize());

        List<PlayerCard> hand = deck.drawHand();
        System.out.println("Gezogene Handkarten:");
        hand.forEach(c -> System.out.println(" - " + c.getCardName()));
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodDebugDeckPool(GameService gameService) {
        GameParameters params = gameService.getGameParameters();
        List<PlayerCard> pool = gameService.getAllPlayerCards().stream()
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
        PlayerCard card = all.stream().filter(c -> "PLAYER_BOTH_SPONTANEOUS_STUDY".equals(c.getCardId())).findFirst().orElse(null);
        if (card == null) {
            System.out.println("Testcard PLAYER_BOTH_SPONTANEOUS_STUDY not found.");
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

            gameService.playPlayerCard(card, ctx);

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
                .filter(c -> "PLAYER_BOTH_SPONTANEOUS_STUDY".equals(c.getCardId()))
                .findFirst()
                .orElse(null);

        if (card == null) {
            System.out.println("Testcard PLAYER_BOTH_SPONTANEOUS_STUDY not found.");
            return;
        }

        System.out.println("ChoiceGroups für: " + card.getCardName());

        for (EffectChoiceGroup group : card.getChoiceGroups()) {
            System.out.println("  Gruppe: " + group.getGroupId() + " (pickMode = " + group.getPickMode() + ")");
            for (EffectChoiceOption opt : group.getOptions()) {
                System.out.println("    Option: " + opt.getOptionId() +
                        " | probability = " + opt.getProbability() +
                        " | effect = " + opt.getEffect().getAffectedResourceType() +
                        " " + opt.getEffect().getOperatorType() +
                        " " + opt.getEffect().getEffectValue());
            }
        }
        System.out.println("\n========================================================================================================");
    }

    public static void methodChooseFieldOfStudy(GameService gameService, String playerId) {
        List<FieldOfStudy> fos = gameService.getAllFieldOfStudy();
        if (fos.isEmpty()) { System.out.println("No field of study found."); return; }

        System.out.println("Verfügbare Studienfächer: ID : Studiengang");
        for (FieldOfStudy f : fos) System.out.println(" - " + f.getFieldOfStudyId() + " : " + f.getFieldOfStudyName());

        String pick = prompt("Bitte gib die ID eines Studienfachs ein: ");

        // Player erzeugen und **ID setzen**, damit CardService/ModuleService dieselbe ID sehen
        CURRENT_PLAYER = gameService.createDefaultPlayerFromParams();
        CURRENT_PLAYER.setPlayerId(playerId);               // <<< WICHTIG
        CURRENT_PLAYER.setPlayerName("ConsoleTester");      // optional

        boolean ok = gameService.chooseFieldOfStudyById(pick);
        if (!ok) { System.out.println("Ungültige ID."); CURRENT_PLAYER = null; return; }

        SELECTED_FIELD_ID = CURRENT_PLAYER.getFieldOfStudy().getFieldOfStudyId();
        CURRENT_PLAYER_ID = playerId;

        System.out.println("Gewählt: " + CURRENT_PLAYER.getFieldOfStudy());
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

    public static void methodApplyTraitStarsToPlayer(GameService gameService, String playerId) throws SQLException {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte erst Studiengang wählen."); return; }

        Map<String,Integer> deltas = gameService.finalizeCharacteristicsAndApply(playerId);

        System.out.println("\nAngewandte Änderungen:");
        boolean anyApplied = false;
        for (Map.Entry<String,Integer> e : deltas.entrySet()) {
            String id = e.getKey();
            Skill s = CURRENT_PLAYER.getSkillById(id);
            if (s != null) {
                anyApplied = true;
                int delta = e.getValue();
                System.out.println(" - " + s.getSkillName() + " (" + id + "): "
                        + (delta >= 0 ? "+" : "") + delta
                        + "  -> neuer Wert: " + s.getSkillCurrentValue());
            }
        }
        if (!anyApplied) System.out.println(" (keine)");

        System.out.println("\nVerschoben (Skill noch nicht freigeschaltet):");
        boolean anyDeferred = false;
        for (Map.Entry<String,Integer> e : deltas.entrySet()) {
            String id = e.getKey();
            if (CURRENT_PLAYER.getSkillById(id) == null) {
                anyDeferred = true;
                int delta = e.getValue();
                System.out.println(" - " + id + ": " + (delta >= 0 ? "+" : "") + delta
                        + "  (wirkt automatisch beim ersten Modul-Unlock dieses Skills)");
            }
        }
        if (!anyDeferred) System.out.println(" (keine)");

        System.out.println("\n========================================================================================================");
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
            // Eigenschaften laden
            List<Characteristic> traits = gameService.getAllCharacteristics();
            if (traits.isEmpty()) {
                System.out.println("Keine Charaktereigenschaften gefunden.");
                return;
            }

            // Skill-Namen + optionaler Studiengangsfilter vorbereiten (allowedSkillIds effektiv final!)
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

            // Pro Eigenschaft die Regeln ausgeben
            for (Characteristic t : traits) {
                // IMMER mutable Kopie erzeugen, bevor filtern/sortieren:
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

    public static void methodShowModulesByCurriculumType(GameService gameService) {
        if (SELECTED_FIELD_ID == null || SELECTED_FIELD_ID.isBlank()) {
            System.out.println("Kein Studiengang gewählt. Bitte zuerst methodChooseFieldOfStudy(gameService) ausführen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }

        try {
            List<CurriculumArea> areas = gameService.getCurriculumAreas(SELECTED_FIELD_ID);
            if (areas.isEmpty()) {
                System.out.println("Keine Module/Areas gefunden.");
                System.out.println("\n========================================================================================================\n");
                return;
            }

            // === Gruppieren in Einfügereihenfolge (ROWID) ===
            class Mod { String id; String name; int cp; Mod(String i, String n, int c){id=i;name=n;cp=c;} }
            class AreaGroup {
                String id, name;
                int req; Integer minReq, maxReq;
                List<Mod> mods = new ArrayList<>();
                AreaGroup(String id, String name, int req, Integer min, Integer max) {
                    this.id=id; this.name=name; this.req=req; this.minReq=min; this.maxReq=max;
                }
            }
            class TypeGroup {
                String id, name;
                LinkedHashMap<String, AreaGroup> areas = new LinkedHashMap<>();
            }

            LinkedHashMap<String, TypeGroup> types = new LinkedHashMap<>();
            for (CurriculumArea  a : areas) {
                String typeId = a.getCurriculumTypeId();
                TypeGroup tg = types.computeIfAbsent(typeId, k -> {
                    TypeGroup t = new TypeGroup();
                    t.id = typeId;
                    t.name = typeId;
                    return t;
                });
                AreaGroup ag = tg.areas.computeIfAbsent(a.getId(), k -> new AreaGroup(
                        a.getId(), a.getName(), a.getRequiredCredits(), a.getMinRequired(), a.getMaxRequired()
                ));
                for (CurriculumModuleEntry me : a.getModules()) {
                    String mname = (me.getModuleName() != null ? me.getModuleName() : "-");
                    int cp = (me.getCredits() != null ? me.getCredits() : 0);
                    ag.mods.add(new Mod(me.getModuleId(), mname, cp));
                }
            }

            System.out.println("=== Module nach Curriculum-Type & Area für " + SELECTED_FIELD_ID + " ===");

            for (TypeGroup tg : types.values()) {
                boolean splitPerArea = "CT_AM".equals(tg.id) || "CT_SM".equals(tg.id);

                if (splitPerArea) {
                    // Eigene Tabelle je Area (CT_AM / CT_SM)
                    for (AreaGroup ag : tg.areas.values()) {
                        int moduleCount = ag.mods.size();
                        int sumCp = ag.mods.stream().mapToInt(m -> m.cp).sum();
                        String reqText = formatRequiredText(ag.req, ag.minReq, ag.maxReq);

                        // Headerblock
                        System.out.printf("\n[%s] %s  –  [%s] %s  (%d Module, Σ KP = %d, benötigter KP = %s)\n",
                                tg.id, tg.name, ag.id, ag.name, moduleCount, sumCp, reqText);

                        // Tabelle je Area
                        String[] headers = { "module_id", "credits", "module_name" };
                        boolean[] align  = { false,        true,      false        };
                        List<String[]> data = new ArrayList<>();

                        for (Mod m : ag.mods) {
                            data.add(new String[] { m.id, String.valueOf(m.cp), m.name });
                        }

                        if (data.isEmpty()) {
                            System.out.println("(keine Module)");
                        } else {
                            printTable(headers, data, align);
                        }
                    }

                } else {
                    // ---- Ein Block pro Typ (wie bisher), 'benötigter KP' typweit korrekt (fixed oder min–max) ----
                    int moduleCount = tg.areas.values().stream().mapToInt(a -> a.mods.size()).sum();
                    int sumCp = tg.areas.values().stream().flatMap(a -> a.mods.stream()).mapToInt(m -> m.cp).sum();

                    int fixedSum = tg.areas.values().stream().mapToInt(a -> a.req).sum();
                    Integer minSum = tg.areas.values().stream().map(a -> a.minReq).allMatch(Objects::isNull) ? null
                            : tg.areas.values().stream().map(a -> a.minReq != null ? a.minReq : 0).reduce(0, Integer::sum);
                    Integer maxSum = tg.areas.values().stream().map(a -> a.maxReq).allMatch(Objects::isNull) ? null
                            : tg.areas.values().stream().map(a -> a.maxReq != null ? a.maxReq : 0).reduce(0, Integer::sum);
                    String reqText = (fixedSum > 0) ? String.valueOf(fixedSum)
                            : (minSum != null && maxSum != null ? (minSum + "–" + maxSum) : "0");

                    System.out.printf("\n[%s] %s  (%d Module, Σ KP = %d, benötigter KP = %s)\n",
                            tg.id, tg.name, moduleCount, sumCp, reqText);

                    String[] headers = { "area_id", "area_name", "module_id", "credits", "module_name" };
                    boolean[] align  = { false,     false,       false,       true,      false         };
                    List<String[]> data = new ArrayList<>();

                    for (AreaGroup ag : tg.areas.values()) {
                        if (ag.mods.isEmpty()) {
                            data.add(new String[] { ag.id, ag.name, "-", "0", "-" });
                        } else {
                            for (Mod m : ag.mods) {
                                data.add(new String[] { ag.id, ag.name, m.id, String.valueOf(m.cp), m.name });
                            }
                        }
                    }
                    printTable(headers, data, align);
                }
            }

        } catch (Exception e) {
            System.err.println("DB-Fehler: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodShowCurriculumTypeCreditRequirements(GameService gameService) {
        if (SELECTED_FIELD_ID == null || SELECTED_FIELD_ID.isBlank()) {
            System.out.println("Kein Studiengang gewählt. Bitte zuerst methodChooseFieldOfStudy(gameService) ausführen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }

        try {
            List<CurriculumArea> areas = gameService.getCurriculumAreas(SELECTED_FIELD_ID);
            if (areas.isEmpty()) {
                System.out.println("Keine Anforderungen gefunden.");
                System.out.println("\n========================================================================================================\n");
                return;
            }

            System.out.println("=== Kreditpunkt-Anforderungen nach Area für " + SELECTED_FIELD_ID + " ===");

            String[] headers = { "curriculum_type", "area_id", "area_name", "required", "min", "max" };
            boolean[] align  = { false,             false,     false,       true,       true,  true  };

            List<String[]> rows = new ArrayList<>();
            for (CurriculumArea a : areas) {
                rows.add(new String[] {
                        a.getCurriculumTypeId(),
                        a.getId(),
                        a.getName(),
                        String.valueOf(a.getRequiredCredits()),
                        a.getMinRequired() != null ? a.getMinRequired().toString() : null,
                        a.getMaxRequired() != null ? a.getMaxRequired().toString() : null
                });
            }

            printTable(headers, rows, align);
        } catch (Exception e) {
            System.err.println("Fehler: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodShowCurriculumOverview(GameService gameService) {
        methodShowCurriculumTypeCreditRequirements(gameService);
        methodShowModulesByCurriculumType(gameService);
    }

    public static void methodModuleMinibossAndExamDemo(GameService gameService, String playerId) {
        if (SELECTED_FIELD_ID == null || SELECTED_FIELD_ID.isBlank() || CURRENT_PLAYER == null) {
            System.out.println("Kein Studiengang/Spieler gesetzt. Bitte zuerst methodChooseFieldOfStudy(...) ausführen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }

        try {
            Player player = CURRENT_PLAYER;

            String moduleId = prompt("Modul-ID eingeben (z.B. m1): ");
            if (moduleId.isBlank()) {
                System.out.println("Abbruch: leere Modul-ID.");
                System.out.println("\n========================================================================================================\n");
                return;
            }

            gameService.moduleRegisterForExam(playerId, moduleId, player);
            System.out.println("Prüfung registriert für Modul " + moduleId + ".");

            int minibossReq = gameService.moduleGetMinibossRequiredLearning(playerId, moduleId, player);
            System.out.println("Miniboss benötigt Lernfortschritt: " + minibossReq);
            int granted = gameService.moduleGrantMinibossExamStartBonus(playerId, moduleId, player);
            System.out.println("Startbonus nach Miniboss: +" + granted + " Lernpunkte.");

            int[] pr = gameService.moduleProgressAndRequired(playerId, moduleId, player);
            System.out.println("Aktueller Lernfortschritt: " + pr[0] + " / benötigt: " + pr[1]);

            int add = promptIntInRange("Zusätzliche Lernpunkte für Prüfung eingeben (z.B. 80): ", -10000, 10000);
            OperatorType op = add < 0 ? OperatorType.SUBTRACTION : OperatorType.ADDITION;
            gameService.moduleApplyLearning(playerId, moduleId, player, op, Math.abs(add));
            System.out.println("Lernfortschritt angewendet: " + op + " " + Math.abs(add));

            int[] pr2 = gameService.moduleProgressAndRequired(playerId, moduleId, player);
            System.out.println("Aktueller Lernfortschritt: " + pr2[0] + " / benötigt: " + pr2[1]);

            ModuleService.ExamContext ctx = new ModuleService.ExamContext(0,0,0,0,0.0);
            Map<String, Integer> before = snapshotSkills(player);
            ModuleService.ExamResult res = gameService.moduleEvaluate(playerId, moduleId, player, ctx);

            System.out.println("\n=== Ergebnis ===");
            System.out.println("Bestanden? " + (res.passed() ? "JA" : "NEIN")
                    + " | ΔStress = " + res.deltaStress() + " | ΔEnergy = " + res.deltaEnergy());

            printSkillDelta(player, before);

            Map<String,Integer> after = snapshotSkills(player);
            printUnlockDetails(gameService, playerId, player, before, after);

        } catch (Exception e) {
            System.err.println("Fehler: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodModuleApplyLearningInteractive(GameService gameService, String playerId) {
        if (SELECTED_FIELD_ID == null || SELECTED_FIELD_ID.isBlank() || CURRENT_PLAYER == null) {
            System.out.println("Kein Studiengang/Spieler gesetzt. Bitte zuerst methodChooseFieldOfStudy(...) ausführen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }
        try {
            Player player = CURRENT_PLAYER;

            String moduleId = prompt("Modul-ID eingeben: ");
            if (moduleId.isBlank()) {
                System.out.println("Abbruch: leere Modul-ID.");
                System.out.println("\n========================================================================================================\n");
                return;
            }

            gameService.moduleRegisterForExam(playerId, moduleId, player);

            int[] pr0 = gameService.moduleProgressAndRequired(playerId, moduleId, player);
            System.out.println("Start-Fortschritt: " + pr0[0] + " / benötigt: " + pr0[1]);

            System.out.println("Operator wählen: 1=ADD, 2=SUB, 3=MUL, 4=DIV");
            int opSel = promptIntInRange("Eingabe (1-4): ", 1, 4);
            OperatorType op = switch (opSel) {
                case 1 -> OperatorType.ADDITION;
                case 2 -> OperatorType.SUBTRACTION;
                case 3 -> OperatorType.MULTIPLICATION;
                case 4 -> OperatorType.DIVISION;
                default -> OperatorType.ADDITION;
            };

            int value = promptIntInRange("Wert: ", -10000, 10000);
            if (op == OperatorType.DIVISION && value == 0) {
                System.out.println("Division durch 0 nicht erlaubt. Abbruch.");
                System.out.println("\n========================================================================================================\n");
                return;
            }
            if (op == OperatorType.ADDITION || op == OperatorType.SUBTRACTION) value = Math.abs(value);

            gameService.moduleApplyLearning(playerId, moduleId, player, op, value);
            System.out.println("Angewendet: " + op + " " + value + " auf Modul " + moduleId + ".");

            int[] pr = gameService.moduleProgressAndRequired(playerId, moduleId, player);
            System.out.println("Aktueller Lernfortschritt: " + pr[0] + " / benötigt: " + pr[1]);

            String eval = prompt("Jetzt Prüfung auswerten? (y/N): ");
            if (eval.equalsIgnoreCase("y")) {
                ModuleService.ExamContext ctx = new ModuleService.ExamContext(0,0,0,0,0.0);
                Map<String, Integer> before = snapshotSkills(player);
                ModuleService.ExamResult res = gameService.moduleEvaluate(playerId, moduleId, player, ctx);
                System.out.println("Bestanden? " + (res.passed() ? "JA" : "NEIN")
                        + " | ΔStress=" + res.deltaStress() + " | ΔEnergy=" + res.deltaEnergy());

                printSkillDelta(player, before);

                Map<String,Integer> after = snapshotSkills(player);
                printUnlockDetails(gameService, playerId, player, before, after);
            }

        } catch (Exception e) {
            System.err.println("Fehler: " + e.getMessage());
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodRunTurnDemo(GameService gameService, String playerId) {
        if (SELECTED_FIELD_ID == null || SELECTED_FIELD_ID.isBlank() || CURRENT_PLAYER == null) {
            System.out.println("Kein Studiengang/Spieler gesetzt. Bitte zuerst methodChooseFieldOfStudy(...) ausführen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }

        try {
            Player player = CURRENT_PLAYER;
            GameContext ctx = new GameContext(player, 42L); // deterministisch
            TurnManager tm = new TurnManager(gameService);

            // Round-Phase wählen (Spielphase, nicht Kartenphase!)
            System.out.println("Verfügbare Spielphasen: LECTURE_PERIOD, EXAMINATION_PERIOD, LECTURE_FREE_PERIOD, REPEAT_EXAMINATION");
            String pick = prompt("Bitte gib die Spielphase ein: ").trim().toUpperCase();
            RoundPhaseType round;
            try {
                round = RoundPhaseType.valueOf(pick);
            } catch (IllegalArgumentException ex) {
                System.out.println("Ungültige Spielphase.");
                System.out.println("\n========================================================================================================\n");
                return;
            }

            // Aktives Modul setzen (nur Fallback; automatische Prüfungs-Registrierung *nur* in Prüfungsrunden)
            String moduleId = prompt("Aktive Modul-ID setzen (leer für 'ohne'): ").trim();
            if (!moduleId.isBlank()) {
                ctx.setActiveModuleId(moduleId);
                // In Prüfungsrunden optional direkt registrieren (damit EXAM-Verteilung greift)
                if (round == RoundPhaseType.EXAMINATION_PERIOD || round == RoundPhaseType.REPEAT_EXAMINATION) {
                    try {
                        gameService.moduleRegisterForExam(playerId, moduleId, player);
                        System.out.println("Aktives Modul: " + moduleId + " (Prüfung registriert).");
                    } catch (Exception e) {
                        System.out.println("[Hinweis] Prüfungsregistrierung fehlgeschlagen: " + e.getMessage());
                    }
                } else {
                    System.out.println("Aktives Modul gesetzt (Fallback für Lernverteilung in der Runde): " + moduleId);
                }
            } else {
                System.out.println("Kein aktives Modul gesetzt – LEARN_PROGRESS-Fallback greift nicht.");
            }

            // Runde starten (Decks: LECTURE/BOTH bzw. EXAM/BOTH je nach RoundPhaseType)
            tm.startRound(ctx, 1337L);

            // Züge ausführen
            while (true) {
                TurnResult res = tm.runSingleTurn(ctx);
                System.out.println("Turn " + tm.getTurnCounter() + " ausgeführt.");
                if (res.phaseEnded()) {
                    System.out.println("Runde beendet nach " + tm.getTurnCounter() + " Turns.");
                    break;
                }
            }

            tm.endPhase(ctx);
            System.out.println("Runde abgeschlossen.");

            if (ctx.getActiveModuleId() != null) {
                int[] pr = gameService.moduleProgressAndRequired(playerId, ctx.getActiveModuleId(), player);
                System.out.println("Modul " + ctx.getActiveModuleId() + " – Lernfortschritt: "
                        + pr[0] + " / benötigt: " + pr[1]);
            }
        } catch (Exception e) {
            System.err.println("Fehler: " + e.getMessage());
        }

        System.out.println("\n========================================================================================================\n");
    }

    public static void methodSelectAndPlayCards(GameService gameService, String playerId) {
        if (SELECTED_FIELD_ID == null || SELECTED_FIELD_ID.isBlank() || CURRENT_PLAYER == null) {
            System.out.println("Kein Studiengang/Spieler gesetzt. Bitte zuerst methodChooseFieldOfStudy(...) ausführen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }

        try {
            Player player = CURRENT_PLAYER;
            GameContext ctx = new GameContext(player, 42L); // deterministisch machen
            GameParameters params = gameService.getGameParameters();

            // Phase wählen
            System.out.println("Verfügbare Phasen: LECTURE, EXAM, BAM, BOTH");
            String pick = prompt("Bitte gib den Phasen-Typ ein: ").trim().toUpperCase();
            CardPhaseType phase;
            try { phase = CardPhaseType.valueOf(pick); }
            catch (IllegalArgumentException ex) {
                System.out.println("Ungültiger Phasen-Typ.");
                System.out.println("\n========================================================================================================\n");
                return;
            }

            String moduleId = prompt("Aktive Modul-ID setzen (leer für 'ohne'): ").trim();
            if (!moduleId.isBlank()) {
                gameService.moduleRegisterForExam(playerId, moduleId, player); // erlaubt bei dir
                ctx.setActiveModuleId(moduleId);
                System.out.println("Aktives Modul: " + moduleId + " (Prüfung registriert).");
            } else {
                System.out.println("Kein aktives Modul gesetzt – LEARN_PROGRESS-Effekte werden ggf. ignoriert.");
            }

            // Deck bauen + MaxTurns bestimmen
            long seed = 1337L;
            Deck<PlayerCard> deck = gameService.buildPlayerCardDeckForRound(gameService.getCurrentContext(), seed);

            // Prüfung: Handkarten darf nicht größer als Deckgröße sein
            if (deck.getHandSize() > gameService.getGameParameters().getDeckPlayerSize()) {
                System.out.printf("[Warn] Handgröße (%d) > Deckgröße (%d). Ziehen wird ggf. < Handgröße sein.%n",
                        deck.getHandSize(), gameService.getGameParameters().getDeckPlayerSize());
            }

            // Maximale Züge berechnen
            int rounds = switch (phase) {
                case LECTURE -> params.getPhaseLectureRounds();
                case EXAM    -> params.getPhaseExamRounds();
                case BAM     -> params.getPhaseRetakeExamRounds();
                case BOTH    -> (params.getPhaseLectureRounds() + params.getPhaseExamRounds());
            };
            int maxTurns = rounds * params.getPhaseTurnsPerRound();
            System.out.println("[TurnDemo] Phase=" + phase + " | rounds=" + rounds
                    + " | turnsPerRound=" + params.getPhaseTurnsPerRound()
                    + " | maxTurns=" + maxTurns);

            int turnCounter = 0;
            while (turnCounter < maxTurns) {
                turnCounter++;

                // Energie pro Zug auffüllen
                int refill = params.getPlayerEnergyPerTurn();
                if (refill > 0) {
                    ResourcePlayer energy = player.get(ResourceType.ENERGY);
                    int newVal = Math.min(energy.getMax(), energy.getCurrent() + refill);
                    energy.setCurrent(newVal);
                }

                // Handkarten ziehen
                List<PlayerCard> hand = deck.drawHand();
                if (hand.isEmpty()) {
                    System.out.println("Deck leer (unerwartet bei Reset-Modus) – abbrechen.");
                    break;
                }

                // Handkarten anzeigen + Preview je Karte
                System.out.println("\n--- Turn " + turnCounter + " | Hand (" + hand.size() + " Karten) ---");
                for (int i = 0; i < hand.size(); i++) {
                    PlayerCard c = hand.get(i);
                    ConsoleTestMethods.Preview prev = previewCardImmediate(c);
                    System.out.printf("  [%d] %s  (Cost=%d)  Preview: ΔE=%+d, ΔS=%+d, Learn=%+d%n",
                            i, c.getCardName(), c.getEnergyConsumption(),
                            prev.deltaEnergy, prev.deltaStress, prev.deltaLearn);
                }
                ResourcePlayer energy = player.get(ResourceType.ENERGY);
                ResourcePlayer stress = player.get(ResourceType.STRESS);
                System.out.printf("Player: ENERGY %d/%d, STRESS %d/%d%n",
                        energy.getCurrent(), energy.getMax(), stress.getCurrent(), stress.getMax());

                // Auswahl in Reihenfolge (z. B. "0,2,1" oder leer = keine)
                List<Integer> idxOrder;
                while (true) {
                    String line = prompt("Karten in Reihenfolge wählen (Indices, Komma-getrennt; leer=keine): ").trim();
                    idxOrder = parseIndexOrder(line, hand.size());
                    if (idxOrder == null) {
                        System.out.println("Eingabe ungültig. Bitte erneut.");
                        continue;
                    }
                    int sumCost = idxOrder.stream().map(hand::get).mapToInt(PlayerCard::getEnergyConsumption).sum();
                    if (sumCost > energy.getCurrent()) {
                        System.out.printf("Zu teuer: Summe Cost=%d > ENERGY %d. Bitte weniger/andere Karten wählen.%n",
                                sumCost, energy.getCurrent());
                        continue;
                    }
                    System.out.printf("Ausgewählt (Cost=%d): %s%n", sumCost, formatSelection(hand, idxOrder));
                    break;
                }

                // Ausführung in Reihenfolge: pro Karte Energiekosten abziehen, dann play()
                for (int idx : idxOrder) {
                    PlayerCard card = hand.get(idx);
                    int cost = Math.max(0, card.getEnergyConsumption());
                    if (cost > 0) player.applyToCurrentResource(ResourceType.ENERGY, OperatorType.SUBTRACTION, cost);
                    gameService.playPlayerCard(card, ctx); // wendet Effekte in Kartenreihenfolge an
                }

                // Gespielte und nicht gespielte Handkarten zurück ins Deck und neu mischen
                deck.reshuffle(hand);

                // Turn-Zusammenfassung
                System.out.printf("Turn %d beendet. ENERGY=%d/%d, STRESS=%d/%d%n",
                        turnCounter, energy.getCurrent(), energy.getMax(), stress.getCurrent(), stress.getMax());
            }

            System.out.println("Phase beendet nach " + turnCounter + " Turns.");
            if (ctx.getActiveModuleId() != null) {
                int[] pr = gameService.moduleProgressAndRequired(playerId, ctx.getActiveModuleId(), player);
                System.out.println("Modul " + ctx.getActiveModuleId() + " – Lernfortschritt: "
                        + pr[0] + " / benötigt: " + pr[1]);
            }
        } catch (Exception e) {
            System.err.println("Fehler: " + e.getMessage());
        }

        System.out.println("\n========================================================================================================\n");
    }

    public static void methodPreviewSequentialOrder() {
        System.out.println("=== Reihenfolge-Vorschau (nur Rechnen, keine Anwendung) ===");
        // Drei synthetische Karten:   (+1), (+2), (*3)  -> 1 + 2 * 3 = 9 (wenn Reihenfolge 0,1,2)
        PlayerCard c1 = makePlayerCard("Seq +1", 0, new Effect(ResourceType.LEARN_PROGRESS, OperatorType.ADDITION, 1));
        PlayerCard c2 = makePlayerCard("Seq +2", 0, new Effect(ResourceType.LEARN_PROGRESS, OperatorType.ADDITION, 2));
        PlayerCard c3 = makePlayerCard("Seq *3", 0, new Effect(ResourceType.LEARN_PROGRESS, OperatorType.MULTIPLICATION, 3));
        List<PlayerCard> hand = List.of(c1, c2, c3);

        String line = prompt("Index-Reihenfolge eingeben (z. B. 0,1,2): ");
        List<Integer> idx = parseIndexOrder(line, hand.size());
        if (idx == null) { System.out.println("Ungültige Eingabe."); return; }

        int accE = 0, accS = 0, accL = 0;
        for (int step = 0; step < idx.size(); step++) {
            PlayerCard card = hand.get(idx.get(step));
            System.out.println("Card[" + step + "]: " + card.getCardName());
            Effect[] effs = card.getCardEffect();
            if (effs != null) {
                for (Effect eff : effs) {
                    OperatorType op = (eff.getOperatorType() != null) ? eff.getOperatorType() : OperatorType.ADDITION;
                    switch (eff.getAffectedResourceType()) {
                        case ENERGY -> accE = applySeq(accE, op, eff.getEffectValue());
                        case STRESS -> accS = applySeq(accS, op, eff.getEffectValue());
                        case LEARN_PROGRESS -> accL = applySeq(accL, op, eff.getEffectValue());
                        default -> {}
                    }
                }
            }
            System.out.printf("  --> kumulativ: ΔE=%d, ΔS=%d, ΔLearn=%d%n", accE, accS, accL);
        }
        System.out.println("Ergebnis: Learn=" + accL + "  (Beispiel 0,1,2 ==> 9)");
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodDistributeLearningOverRegistered(GameService gameService, String playerId) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        Player player = CURRENT_PLAYER;
        // GameContext ctx = new GameContext(player, 1234L); // --> Wenn Ergebnis immer gleich sein soll
        GameContext ctx = new GameContext(player, System.currentTimeMillis()); // --> Wenn Ergebnis unterschiedlich sein soll

        // Prüfungsanmeldungen erfassen
        List<String> plannedExamRegs = new ArrayList<>();
        while (true) {
            String mid = prompt("Modul-ID für PRÜFUNGSANMELDUNG eingeben (leer = fertig): ").trim();
            if (mid.isEmpty()) break;
            try {
                gameService.moduleRegisterForExam(playerId, mid, player);
                plannedExamRegs.add(mid);
                System.out.println("Prüfungsangemeldet: " + mid);
            } catch (Exception e) {
                System.out.println("Fehler bei Prüfungsanmeldung: " + e.getMessage());
            }
        }

        // Optionales Fokus-Modul (nur Fallback)
        String focus = prompt("Optional: FOKUS-Modul (nur Fallback) setzen (leer = keines): ").trim();
        if (!focus.isEmpty()) {
            ctx.setActiveModuleId(focus);
            System.out.println("Fokus-Modul gesetzt: " + focus + "  (Hinweis: wirkt nur, wenn keine prüfungsangemeldeten Module offen sind)");
        }

        int pool = promptIntInRange("LEARN_PROGRESS (ADD) Pool (z. B. 30/120): ", 0, 100000);

        // Debug: echte Kandidaten anzeigen
        List<String> registeredNow = gameService.listRegisteredModuleIds(playerId);
        System.out.println("\nPrüfungsangemeldete (offene) Module aktuell: " + (registeredNow.isEmpty() ? "(keine)" : registeredNow));

        // Verteilungs-Breakdown (identische Logik wie im CardService)
        Map<String,Integer> breakdown = gameService.getModuleService()
                .distributeLearningPoolRandomWithBreakdown(playerId, player, pool, registeredNow, ctx.getRng());

        System.out.println("\nVerteilungs-Breakdown (prüfungsangemeldete & offene Module):");
        if (breakdown.isEmpty()) System.out.println(" (leer – evtl. keine Anmeldungen oder alle bereits voll)");
        for (Map.Entry<String,Integer> e : breakdown.entrySet()) {
            System.out.printf(" - %s: +%d%n", e.getKey(), e.getValue());
        }

        // Fallback nur wenn es KEINE prüfungsangemeldeten Kandidaten gab
        if (breakdown.isEmpty() && !focus.isEmpty() && pool > 0) {
            gameService.moduleApplyLearning(playerId, focus, player, OperatorType.ADDITION, pool);
            System.out.println("Fallback: +" + pool + " auf Fokus-Modul " + focus);
        }

        // Fortschritt ausgeben
        System.out.println("\nFortschritt nach Anwendung:");
        Set<String> all = new LinkedHashSet<>(plannedExamRegs);
        if (!focus.isEmpty()) all.add(focus);
        for (String mid : all) {
            int[] pr = gameService.moduleProgressAndRequired(playerId, mid, player);
            System.out.printf(" - %s: %d / %d%n", mid, pr[0], pr[1]);
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodBossImmediateEffectsDemo(GameService gameService, String playerId) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        Player player = CURRENT_PLAYER;
        GameContext ctx = new GameContext(player, 5678L);

        String mid = prompt("Ein Modul für PRÜFUNGSANMELDUNG (Primärziel) eingeben (leer = keines): ").trim();
        if (!mid.isEmpty()) {
            gameService.moduleRegisterForExam(playerId, mid, player);
            ctx.setActiveModuleId(mid); // optionaler Fallback ist dasselbe Modul; schadet nicht
            System.out.println("Prüfungsangemeldet + Fokus-Modul gesetzt: " + mid);
        } else {
            System.out.println("Kein prüfungsangemeldetes Modul. (Fokus-Modul-Fallback greift nur, wenn gesetzt.)");
        }

        BossCard boss = makeBossCard("Boss: Mix(+E,+S,+L)",
                new Effect(ResourceType.ENERGY, OperatorType.ADDITION, 2),
                new Effect(ResourceType.STRESS, OperatorType.ADDITION, 1),
                new Effect(ResourceType.LEARN_PROGRESS, OperatorType.ADDITION, 10));

        int e0 = player.get(ResourceType.ENERGY).getCurrent();
        int s0 = player.get(ResourceType.STRESS).getCurrent();

        gameService.playBossCard(boss, ctx, player.getPlayerId());

        int e1 = player.get(ResourceType.ENERGY).getCurrent();
        int s1 = player.get(ResourceType.STRESS).getCurrent();
        System.out.printf("Player Δ: ENERGY %+d, STRESS %+d%n", (e1 - e0), (s1 - s0));

        if (!mid.isEmpty()) {
            int[] pr = gameService.moduleProgressAndRequired(playerId, mid, player);
            System.out.printf("Modul %s: %d / %d%n", mid, pr[0], pr[1]);
        }
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodActiveModuleFallback(GameService gameService, String playerId) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        Player player = CURRENT_PLAYER;
        GameContext ctx = new GameContext(player, 9999L);

        String focus = prompt("FOKUS-Modul (nur Fallback) setzen – ohne Prüfungsanmeldung: ").trim();
        if (focus.isEmpty()) { System.out.println("Abbruch: kein Fokus-Modul gesetzt."); return; }
        ctx.setActiveModuleId(focus);

        List<String> registeredNow = gameService.listRegisteredModuleIds(playerId);
        if (!registeredNow.isEmpty()) {
            System.out.println("[Hinweis] Es existieren prüfungsangemeldete Module: " + registeredNow
                    + " – Fallback auf Fokus-Modul greift erst, wenn diese Liste leer ist.");
        }

        int pool = promptIntInRange("LEARN_PROGRESS (ADD) Pool (z. B. 15): ", 0, 100000);
        PlayerCard learnCard = makePlayerCard("Learn +" + pool, 0,
                new Effect(ResourceType.LEARN_PROGRESS, OperatorType.ADDITION, pool));

        gameService.playPlayerCard(learnCard, ctx);

        int[] pr = gameService.moduleProgressAndRequired(playerId, focus, player);
        System.out.printf("Fokus-Modul %s: %d / %d%n", focus, pr[0], pr[1]);
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodPlayRandomPlayerCardDemo(GameService gameService) {
        // Demo-Player & Studienfach/Modul setzen (stand-alone)
        Player player = gameService.createAndInitPlayer("ConsoleDemo_Player");
        String playerId = player.getPlayerId();
        // Versuch: CS_BSC wählen; Fallback auf erstes verfügbares Feld
        boolean fosOk = gameService.chooseFieldOfStudyById("CS_BSC");
        if (!fosOk) {
            List<FieldOfStudy> all = gameService.getAllFieldOfStudy();
            if (!all.isEmpty()) fosOk = gameService.chooseFieldOfStudyById(all.get(0).getFieldOfStudyId());
        }
        GameContext ctx = new GameContext(player, System.currentTimeMillis());
        try { gameService.moduleRegisterForExam(playerId, "inf030", player); } catch (Exception ignored) {}
        ctx.setActiveModuleId("inf030");

        // Zufällige PlayerCard ziehen
        List<PlayerCard> all = gameService.getAllPlayerCards();
        if (all == null || all.isEmpty()) {
            System.out.println("Keine PlayerCards geladen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }
        PlayerCard card = all.get(ctx.getRng().nextInt(all.size()));

        // Vorher-Snapshot
        int e0 = player.get(ResourceType.ENERGY).getCurrent();
        int s0 = player.get(ResourceType.STRESS).getCurrent();
        int[] pr0 = progressOrZero(gameService, playerId, "inf030", player);

        // Ausgabe: Karte + Sofort-Effekte
        System.out.println("=== Random PlayerCard Demo ===");
        System.out.println("Karte: " + card.getCardName() + " [" + card.getCardId() + "]");
        System.out.println("Energiekosten: " + Math.max(0, card.getEnergyConsumption()));
        printImmediateEffects(card.getCardEffect(), "  ");

        // Energiekosten wie im Spiel abziehen, dann Karte spielen
        int cost = Math.max(0, card.getEnergyConsumption());
        if (cost > 0) player.applyToCurrentResource(ResourceType.ENERGY, OperatorType.SUBTRACTION, cost);
        gameService.playPlayerCard(card, ctx);

        // Nachher-Snapshot + Ausgabe
        int e1 = player.get(ResourceType.ENERGY).getCurrent();
        int s1 = player.get(ResourceType.STRESS).getCurrent();
        int[] pr1 = progressOrZero(gameService, playerId, "inf030", player);

        System.out.printf("Player Δ: ENERGY %+d, STRESS %+d%n", (e1 - e0), (s1 - s0));
        System.out.printf("Modul inf030: %d --> %d / %d%n", pr0[0], pr1[0], pr1[1]);
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodPlayRandomBossCardDemo(GameService gameService) {
        // Demo-Player & Studienfach/Modul setzen (stand-alone)
        Player player = gameService.createAndInitPlayer("ConsoleDemo_Boss");
        String playerId = player.getPlayerId();
        boolean fosOk = gameService.chooseFieldOfStudyById("CS_BSC");
        if (!fosOk) {
            List<FieldOfStudy> all = gameService.getAllFieldOfStudy();
            if (!all.isEmpty()) fosOk = gameService.chooseFieldOfStudyById(all.get(0).getFieldOfStudyId());
        }
        GameContext ctx = new GameContext(player, System.currentTimeMillis());
        try { gameService.moduleRegisterForExam(playerId, "inf030", player); } catch (Exception ignored) {}
        ctx.setActiveModuleId("inf030");

        // Zufällige BossCard ziehen
        List<BossCard> all = gameService.getAllBossCards();
        if (all == null || all.isEmpty()) {
            System.out.println("Keine BossCards geladen.");
            System.out.println("\n========================================================================================================\n");
            return;
        }
        BossCard card = all.get(ctx.getRng().nextInt(all.size()));

        // Vorher-Snapshot
        int e0 = player.get(ResourceType.ENERGY).getCurrent();
        int s0 = player.get(ResourceType.STRESS).getCurrent();
        int[] pr0 = progressOrZero(gameService, playerId, "inf030", player);

        // Ausgabe: Karte + Sofort-Effekte
        System.out.println("=== Random BossCard Demo ===");
        System.out.println("Boss-Karte: " + card.getCardName() + " [" + card.getCardId() + "]");
        printImmediateEffects(card.getCardEffect(), "  ");

        // Karte spielen (vereinheitlichte Sofort-Effekt-Logik)
        gameService.playBossCard(card, ctx, playerId);

        // Nachher-Snapshot + Ausgabe
        int e1 = player.get(ResourceType.ENERGY).getCurrent();
        int s1 = player.get(ResourceType.STRESS).getCurrent();
        int[] pr1 = progressOrZero(gameService, playerId, "inf030", player);

        System.out.printf("Player Δ: ENERGY %+d, STRESS %+d%n", (e1 - e0), (s1 - s0));
        System.out.printf("Modul inf030: %d --> %d / %d%n", pr0[0], pr1[0], pr1[1]);
        System.out.println("\n========================================================================================================\n");
    }

    public static void methodSemesterFullCycleDemo(GameService gameService) {
        if (CURRENT_PLAYER == null || SELECTED_FIELD_ID == null) {
            System.out.println("Bitte zuerst methodChooseFieldOfStudy(gameService, playerId) ausführen.");
            return;
        }

        LinkedHashSet<String> semSet = new LinkedHashSet<>();
        while (true) {
            String mid = prompt("Modul-ID für das Semester belegen (leer = fertig): ").trim();
            if (mid.isEmpty()) break;
            semSet.add(mid);
        }
        List<String> semesterMods = new ArrayList<>(semSet);

        final String playerId = CURRENT_PLAYER_ID;
        final Player player   = CURRENT_PLAYER;

        long seedSemester = 20240101L;
        long seedVL1      = 111L;
        long seedVL2      = 222L;
        long seedExam     = 333L;

        GameContext ctx = new GameContext(player, seedSemester);
        SemesterManager sm = new SemesterManager(gameService);
        TurnManager tm = sm.getTurnManager();

        gameService.enrollModulesForSemester(playerId, semesterMods, player);
        ctx.setSemesterModuleIds(semesterMods);
        System.out.println("[Semester] Enrolled for lecture phase: " + semesterMods);

        sm.startNewSemester(ctx, seedSemester);

        // ----------------- Vorlesungsblock 1 -----------------
        System.out.println("\n=== Vorlesungsblock 1 ===");
        sm.startLectureBlock(ctx, seedVL1);
        runTurnsAutoPlay(gameService, tm, ctx, true);
        tm.endPhase(ctx);              // <— Aufräumen empfohlen
        sm.endLectureBlock(ctx);
        printModuleProgressSnapshot(gameService, playerId, player, ctx, semesterMods, "Snapshot nach VL-Block");

        // Reset des VL-Zwischenspeichers zwischen den beiden Vorlesungsblöcken
        sm.resetLectureProgress(ctx);

        // ----------------- Vorlesungsblock 2 -----------------
        System.out.println("\n=== Vorlesungsblock 2 ===");
        if (ctx.isAllSemesterModulesPreparedThisSemester()) {
            System.out.println("[Semester] VL-Block 2 wird übersprungen (alle Minibosse in VL1 besiegt).");
        } else {
            sm.startLectureBlock(ctx, seedVL2);
            runTurnsAutoPlay(gameService, tm, ctx, true);
            tm.endPhase(ctx);          // <— Aufräumen empfohlen
            sm.endLectureBlock(ctx);
            printModuleProgressSnapshot(gameService, playerId, player, ctx, semesterMods, "Snapshot nach VL-Block");
        }

        // ----------------- Prüfungen wählen -----------------
        System.out.println("\n=== Prüfungsanmeldung ===");
        LinkedHashSet<String> enroll = new LinkedHashSet<>();
        while (true) {
            String mid = prompt("Modul-ID für PRÜFUNGSANMELDUNG (leer = weiter): ").trim();
            if (mid.isEmpty()) break;

            if (!semesterMods.contains(mid)) {
                System.out.println(" ! Nur Semester-Module zulässig: " + semesterMods);
                continue;
            }
            try {
                gameService.moduleRegisterForExam(playerId, mid, player);
                enroll.add(mid);
                System.out.println(" -> registriert: " + mid);
            } catch (Exception ex) {
                System.out.println(" ! Fehler: " + ex.getMessage());
            }
        }
        if (!enroll.isEmpty()) sm.registerExams(ctx, new ArrayList<>(enroll));

        // ----------------- Prüfungsphase (mit Miniboss-Startbonus) -----------------
        System.out.println("\n=== Prüfungsphase (mit Miniboss-Startbonus, falls erfüllt) ===");
        sm.beginExamPhase(ctx, seedExam);

        List<String> regs = gameService.listRegisteredModuleIds(playerId);
        printExamProgressSnapshot(gameService, playerId, player, regs);

        runTurnsAutoPlay(gameService, tm, ctx, true);
        tm.endPhase(ctx);              // <— Aufräumen empfohlen

        printExamProgressSnapshot(gameService, playerId, player, regs);

        // Auswertung aller registrierten Prüfungen
        sm.evaluateAllRegisteredExams(ctx);

        // Semester ++ (Retake-Flow ist TODO und wird hier übersprungen)
        sm.incrementSemester(ctx);

        System.out.println("\n=== Ende Semester-Demo ===");
    }

    public static void methodLectureResetAndMinibossBonusDemo(GameService gameService) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        final Player player = CURRENT_PLAYER;
        final String pid    = CURRENT_PLAYER_ID;

        GameContext ctx = new GameContext(player, 777L);
        SemesterManager sm = new SemesterManager(gameService);
        TurnManager tm = sm.getTurnManager();

        sm.startNewSemester(ctx, 777L);

        // VL1
        sm.startLectureBlock(ctx, 101L);
        runTurnsAutoPlay(gameService, tm, ctx, true);
        sm.endLectureBlock(ctx);
        System.out.println("Snapshot nach VL1: " + ctx.getLectureProgressSnapshot());

        // Reset
        sm.resetLectureProgress(ctx);
        System.out.println("Nach Reset: " + ctx.getLectureProgressSnapshot());

        // VL2
        sm.startLectureBlock(ctx, 202L);
        runTurnsAutoPlay(gameService, tm, ctx, true);
        sm.endLectureBlock(ctx);
        System.out.println("Snapshot nach VL2: " + ctx.getLectureProgressSnapshot());

        // Dummy-Registrierung für sichtbaren Effekt (optional)
        while (true) {
            String mid = prompt("Für Miniboss-Bonus-Demo: Modul-ID registrieren (leer = weiter): ").trim();
            if (mid.isEmpty()) break;
            try {
                gameService.moduleRegisterForExam(pid, mid, player);
                System.out.println(" -> registriert: " + mid);
            } catch (Exception ex) {
                System.out.println(" ! " + ex.getMessage());
            }
        }

        // Start Prüfungsphase mit Boni
        sm.beginExamPhase(ctx, 303L);
        tm.endPhase(ctx);
        System.out.println("Prüfungsphase initialisiert (Boni wurden – falls Bedingungen erfüllt – vergeben).");
    }

    public static void methodStressAbortDemo(GameService gameService) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        Player p = CURRENT_PLAYER;
        GameParameters gp = gameService.getGameParameters();

        // Stress kurz vor Limit setzen
        p.get(ResourceType.STRESS).setCurrent(Math.max(0, gp.getPlayerStressLimit() - 1));

        GameContext ctx = new GameContext(p, 8888L);
        TurnManager tm = new TurnManager(gameService);
        tm.startRound(ctx, 8888L);

        System.out.printf("Start: STRESS=%d/%d%n",
                p.get(ResourceType.STRESS).getCurrent(), p.get(ResourceType.STRESS).getMax());

        // Spielen keine Karten, Boss kann Stress erhöhen:
        while (true) {
            tm.beginTurn(ctx);
            tm.playSelectedInOrder(ctx, List.of()); // Spieler spielt nichts
            TurnResult res = tm.endTurnWithKeep(ctx, List.of());
            System.out.printf("Turn %d: STRESS=%d/%d%n", tm.getTurnCounter(),
                    p.get(ResourceType.STRESS).getCurrent(), p.get(ResourceType.STRESS).getMax());
            if (res.phaseEnded()) {
                System.out.println("Phase endete (vermutlich Stresslimit erreicht).");
                break;
            }
        }
        tm.endPhase(ctx);
    }

    public static void methodAllModulesDoneAbortDemo(GameService gameService) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        final Player player = CURRENT_PLAYER;
        final String pid = CURRENT_PLAYER_ID;

        // Prüfungen registrieren
        List<String> regs = new ArrayList<>();
        while (true) {
            String mid = prompt("Modul-ID für schnelle 'alle fertig'-Demo (leer=end): ").trim();
            if (mid.isEmpty()) break;
            try {
                gameService.moduleRegisterForExam(pid, mid, player);
                regs.add(mid);
            } catch (Exception ex) {
                System.out.println(" ! " + ex.getMessage());
            }
        }
        if (regs.isEmpty()) {
            System.out.println("Keine Module registriert – Abbruch.");
            return;
        }

        // Lernfortschritt direkt auf 'erfüllt' setzen
        for (String mid : regs) {
            int[] pr = gameService.moduleProgressAndRequired(pid, mid, player);
            int need = Math.max(0, pr[1] - pr[0]);
            if (need > 0) gameService.moduleApplyLearning(pid, mid, player, OperatorType.ADDITION, need);
            int[] pr2 = gameService.moduleProgressAndRequired(pid, mid, player);
            System.out.printf(" -> %s: %d / %d%n", mid, pr2[0], pr2[1]);
        }

        // Prüfungsphase starten
        GameContext ctx = new GameContext(player, 4242L);
        TurnManager tm = new TurnManager(gameService);
        tm.startRound(ctx, 4242L);

        // Ein paar Turns laufen lassen; sollte sofort/rasch enden
        while (true) {
            tm.beginTurn(ctx);
            tm.playSelectedInOrder(ctx, List.of());
            TurnResult res = tm.endTurnWithKeep(ctx, List.of());
            if (res.phaseEnded()) {
                System.out.println("Phase endete durch allModulesDone=true.");
                break;
            }
        }
        tm.endPhase(ctx);
    }

    public static void methodLecturePoolDistributionDemo(GameService gameService) {
        if (CURRENT_PLAYER == null) { System.out.println("Bitte zuerst methodChooseFieldOfStudy(...) ausführen."); return; }
        final Player player = CURRENT_PLAYER;
        final String pid    = CURRENT_PLAYER_ID;

        GameContext ctx = new GameContext(player, 5151L);
        TurnManager tm = new TurnManager(gameService);

        // VL-Block starten und Lecture-Mode explizit aktivieren
        ctx.enableLectureProgressMode(true);
        tm.startRound(ctx, 5151L);

        // eingeschriebene/offene Module bestimmen (hier: vorhandene PlayerModule außer PASSED)
        List<String> enrolled = gameService.listEnrolledModuleIds(pid);
        if (enrolled.isEmpty()) {
            System.out.println("Keine eingeschriebenen Module vorhanden. Registriere ein Modul für die Demo.");
            String mid = prompt("Modul-ID: ").trim();
            if (!mid.isEmpty()) {
                gameService.moduleRegisterForExam(pid, mid, player); // erzeugt PlayerModule
                enrolled = gameService.listEnrolledModuleIds(pid);
            }
        }

        // (Optional) auch im Context hinterlegen, damit andere Anzeigen (Snapshots) konsistent sind
        if (!enrolled.isEmpty()) {
            ctx.setSemesterModuleIds(enrolled);
        }

        int pool = promptIntInRange("VL-Pool (LEARN_PROGRESS, ADD) eingeben (z. B. 25): ", 0, 100000);
        if (pool > 0 && !enrolled.isEmpty()) {
            Map<String,Integer> bd = gameService.distributeLectureBufferCappedWithBreakdown(
                    ctx, pool, enrolled, ctx.getRng());
            int applied = bd.values().stream().mapToInt(Integer::intValue).sum();
            System.out.println("Verteilt (capped): applied=" + applied
                    + " über " + enrolled.size() + " Module | breakdown=" + bd);
        }

        System.out.println("VL-Snapshot: " + ctx.getLectureProgressSnapshot());
        tm.endPhase(ctx);
    }




    // ---------- Private Helper ----------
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

    private static void printTable(String[] headers, List<String[]> rows, boolean[] rightAlign) {
        // Nulls zu "-" normalisieren und gleichzeitig Max-Breiten bestimmen
        int cols = headers.length;
        int[] widths = new int[cols];
        for (int c = 0; c < cols; c++) widths[c] = headers[c].length();

        List<String[]> norm = new ArrayList<>(rows.size());
        for (String[] r : rows) {
            String[] n = new String[cols];
            for (int c = 0; c < cols; c++) {
                String cell = (c < r.length && r[c] != null) ? r[c] : "-";
                n[c] = cell;
                widths[c] = Math.max(widths[c], cell.length());
            }
            norm.add(n);
        }

        // Formatstrings bauen (links oder rechts)
        StringBuilder fmtHeader = new StringBuilder();
        StringBuilder fmtRow    = new StringBuilder();
        StringBuilder sep       = new StringBuilder();

        for (int c = 0; c < cols; c++) {
            if (c > 0) { fmtHeader.append(" | "); fmtRow.append(" | "); sep.append("-+-"); }
            // Header immer linksbündig
            fmtHeader.append("%-").append(widths[c]).append('s');
            // Zeile: je nach Ausrichtung
            fmtRow.append(rightAlign != null && rightAlign[c] ? "%" : "%-")
                    .append(widths[c]).append('s');
            // Separator
            sep.append(repeat('-', widths[c]));
        }
        String headerLine = String.format(fmtHeader.toString(), (Object[]) headers);
        System.out.println(headerLine);
        System.out.println(sep);

        // Zeilen drucken
        String rowFmt = fmtRow.append("%n").toString();
        for (String[] r : norm) {
            System.out.printf(rowFmt, (Object[]) r);
        }
    }

    private static String repeat(char ch, int n) {
        if (n <= 0) return "";
        char[] arr = new char[n];
        Arrays.fill(arr, ch);
        return new String(arr);
    }

    private static Map<String,Integer> snapshotSkills(Player p) {
        Map<String,Integer> m = new HashMap<>();
        if (p.getSkillSet() != null) {
            for (Skill s : p.getSkillSet()) {
                m.put(s.getSkillId(), s.getSkillCurrentValue());
            }
        }
        return m;
    }

    private static void printSkillDelta(Player p, Map<String,Integer> before) {
        Map<String,Integer> after = snapshotSkills(p);
        Set<String> all = new HashSet<>(before.keySet());
        all.addAll(after.keySet());

        System.out.println("Skill-Änderungen:");
        boolean any = false;
        for (String id : all) {
            int b = before.getOrDefault(id, 0);
            int a = after.getOrDefault(id, 0);
            int d = a - b;
            if (d != 0) {
                any = true;
                Skill s = p.getSkillById(id);
                String name = (s != null ? s.getSkillName() : id);
                System.out.printf(" - %s (%s): %+d  -> neu: %d%n", name, id, d, a);
            }
        }
        if (!any) System.out.println(" (keine)");
    }

    private static void printUnlockDetails(GameService gameService, String playerId, Player p,
                                           Map<String,Integer> before, Map<String,Integer> after) {
        // Neu hinzugekommene Skills
        List<String> unlocked = new ArrayList<>();
        for (String id : after.keySet()) if (!before.containsKey(id)) unlocked.add(id);
        if (unlocked.isEmpty()) return;

        Map<String,Integer> baselines;
        try {
            baselines = gameService.previewSkillDeltas(playerId); // kann SQLException werfen
        } catch (Exception e) {
            baselines = Collections.emptyMap();
        }

        boolean printedHeader = false;
        for (String id : unlocked) {
            int val = after.getOrDefault(id, 0);
            int base = baselines.getOrDefault(id, 0);
            Skill s = p.getSkillById(id);
            String name = (s != null ? s.getSkillName() : id);

            // Fall A: Baseline=0 --> Reward komplett für Freischaltung verbraucht, Wert bleibt 0
            if (val == 0 && base == 0) {
                if (!printedHeader) { System.out.println("Neu freigeschaltet:"); printedHeader = true; }
                System.out.println(" - " + name + " (" + id + "): Wert 0 (Reward für Freischaltung verbraucht)");
            }
            // Fall B: Baseline>0 --> Reward verbraucht, Baseline gesetzt
            else if (val == base && base > 0) {
                if (!printedHeader) { System.out.println("Neu freigeschaltet:"); printedHeader = true; }
                System.out.println(" - " + name + " (" + id + "): Wert " + val + " (Baseline +" + base + ", Reward für Freischaltung verbraucht)");
            }
        }
    }

    private static final class Preview {
        int deltaEnergy, deltaStress, deltaLearn;
    }

    private static Preview previewCardImmediate(PlayerCard card) {
        Preview p = new Preview();
        Effect[] effects = card.getCardEffect();
        if (effects == null) return p;

        for (Effect eff : effects) {
            ResourceType rt = eff.getAffectedResourceType();
            OperatorType op = eff.getOperatorType(); // kann null sein --> default ADDITION
            int val = eff.getEffectValue();
            int sign = (op == OperatorType.SUBTRACTION) ? -1 : 1;

            switch (rt) {
                case ENERGY -> p.deltaEnergy += sign * val;
                case STRESS -> p.deltaStress += sign * val;
                case LEARN_PROGRESS -> p.deltaLearn += sign * val; // nur Info
                default -> { /* andere Ziele in Preview ignorieren */ }
            }
        }
        return p;
    }

    private static List<Integer> parseIndexOrder(String line, int handSize) {
        if (line.isBlank()) return List.of();
        String[] parts = line.split(",");
        List<Integer> out = new ArrayList<>();
        Set<Integer> used = new HashSet<>();
        try {
            for (String s : parts) {
                int i = Integer.parseInt(s.trim());
                if (i < 0 || i >= handSize) return null;
                if (!used.add(i)) return null; // keine Duplikate in der Auswahl
                out.add(i);
            }
            return out;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatSelection(List<PlayerCard> hand, List<Integer> idxOrder) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < idxOrder.size(); k++) {
            int i = idxOrder.get(k);
            PlayerCard c = hand.get(i);
            sb.append('[').append(i).append("] ").append(c.getCardName());
            if (k < idxOrder.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    private static int applySeq(int acc, OperatorType op, int val) {
        if (op == null) op = OperatorType.ADDITION;
        return switch (op) {
            case ADDITION       -> acc + val;
            case SUBTRACTION    -> acc - val;
            case MULTIPLICATION -> acc * val;
            case DIVISION       -> (val == 0 ? acc : acc / val);
        };
    }

    private static PlayerCard makePlayerCard(String name, int energyCost, Effect... effects) {
        PlayerCard c = new PlayerCard();
        c.setCardId(UUID.randomUUID().toString());
        c.setCardName(name);
        c.setEnergyConsumption(energyCost);
        c.setCardEffect(effects);
        c.setCardPhaseType(new CardPhaseType[]{ CardPhaseType.BOTH });
        return c;
    }

    private static BossCard makeBossCard(String name, Effect... effects) {
        BossCard c = new BossCard();
        c.setCardId(UUID.randomUUID().toString());
        c.setCardName(name);
        c.setCardEffect(effects);
        c.setCardPhaseType(new CardPhaseType[]{ CardPhaseType.BOTH });
        return c;
    }

    private static void printImmediateEffects(Effect[] effects, String prefix) {
        if (effects == null || effects.length == 0) {
            System.out.println(prefix + "(keine Sofort-Effekte)");
            return;
        }
        System.out.println(prefix + "Sofort-Effekte:");
        for (Effect e : effects) {
            if (e == null) continue;
            System.out.printf("%s- %s %s %d%n",
                    prefix,
                    e.getAffectedResourceType(),
                    e.getOperatorType(),
                    e.getEffectValue());
        }
    }

    private static int[] progressOrZero(GameService gameService, String playerId, String moduleId, Player player) {
        try {
            return gameService.moduleProgressAndRequired(playerId, moduleId, player);
        } catch (Exception ex) {
            return new int[]{0,0};
        }
    }

    private static String formatRequiredText(int required, Integer min, Integer max) {
        if (required > 0) return String.valueOf(required);
        if (min != null && max != null) return min + "–" + max;
        if (min != null) return String.valueOf(min);
        if (max != null) return String.valueOf(max);
        return "0";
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

    private static void runTurnsAutoPlay(GameService gameService, TurnManager tm, GameContext ctx, boolean keepNone) {
        int rounds = switch (ctx.getRoundPhase()) {
            case LECTURE_PERIOD      -> gameService.getGameParameters().getPhaseLectureRounds();
            case LECTURE_FREE_PERIOD -> gameService.getGameParameters().getPhaseLectureFreeRounds();
            case EXAMINATION_PERIOD  -> gameService.getGameParameters().getPhaseExamRounds();
            case REPEAT_EXAMINATION  -> gameService.getGameParameters().getPhaseRetakeExamRounds();
        };
        int maxTurns = rounds * gameService.getGameParameters().getPhaseTurnsPerRound();

        int safety = 0;
        while (safety++ < maxTurns + 5) {
            tm.beginTurn(ctx);

            List<Integer> order = pickPlayableOrder(
                    tm.getCurrentHand(),
                    ctx.getPlayer().get(ResourceType.ENERGY).getCurrent()
            );

            tm.playSelectedInOrder(ctx, order);

            // aktuell: nichts behalten
            TurnResult res = tm.endTurnWithKeep(ctx, keepNone ? List.of() : List.of());

            System.out.printf(" - Turn %d: played=%d, kept=%d%n",
                    tm.getTurnCounter(), order.size(), tm.getCarryOverKept().size());

            if (res.phaseEnded()) {
                System.out.println(" -> Runde beendet.");
                break;
            }
        }
    }

    private static List<Integer> pickPlayableOrder(List<PlayerCard> hand, int energyAvail) {
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            pairs.add(new int[]{ i, Math.max(0, hand.get(i).getEnergyConsumption()) });
        }
        pairs.sort(Comparator.comparingInt(a -> a[1])); // billig zuerst
        List<Integer> order = new ArrayList<>();
        int left = energyAvail;
        for (int[] p : pairs) {
            if (p[1] <= left) { order.add(p[0]); left -= p[1]; }
        }
        return order;
    }

    private static void printModuleProgressSnapshot(GameService gameService, String playerId, Player player, GameContext ctx, List<String> moduleIds, String label) {
        System.out.println("\n--- " + label + " ---");
        Map<String,Integer> vlSnap = ctx.getLectureProgressSnapshot();
        for (String mid : moduleIds) {
            int[] examPR = gameService.moduleProgressAndRequired(playerId, mid, player); // [progress, required] für Prüfung
            int miniReq  = gameService.moduleGetMinibossRequiredLearning(playerId, mid, player);
            int vlNow    = vlSnap.getOrDefault(mid, 0);
            System.out.printf(" %s | VL: %d / %d | EXAM: %d / %d%n",
                    mid, vlNow, miniReq, examPR[0], examPR[1]);
        }
    }

    private static void printExamProgressSnapshot(GameService gs, String playerId, Player player, List<String> registered) {
        if (registered == null || registered.isEmpty()) {
            System.out.println("--- Exam-Snapshot --- (keine registrierten Module)");
            return;
        }
        System.out.println("\n--- Snapshot in der Prüfungsphase ---");
        for (String mid : registered) {
            int[] pr = gs.moduleProgressAndRequired(playerId, mid, player);
            System.out.printf(" %s | EXAM: %d / %d%n", mid, pr[0], pr[1]);
        }
    }


}