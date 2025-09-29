package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.storage.CurriculumStorage;
import de.uniol.studycards.gamelogic.*;
import de.uniol.studycards.gamelogic.cache.CardCache;
import de.uniol.studycards.gamelogic.common.Clamp;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.card.deck.DeckBuilder;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.effect.Effect;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.module.ModuleState;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;

import java.sql.SQLException;
import java.util.*;

/**
 * Facade for gameplay operations used by the UI layer.
 */
public class GameService {
    private final DataRepository repo;
    private GameParameters gameParameters;
    private CardCache<PlayerCard> playerCardCache;
    private CardCache<BossCard> bossCardCache;
    private List<FieldOfStudy> fieldOfStudyList;
    private final Map<String, Map<String,Integer>> characteristicStarsCache = new HashMap<>();
    private Map<String, List<CharTraitSkillBonus>> bonusByCharTrait;

    private CharacteristicService charService;
    private ModuleService moduleService;
    private final CardService cardService;
    private GameContext ctx;
    private SemesterManager semesterManager;
    private TurnManager turnManager;

    public GameService(DataRepository repo) {
        this.repo = repo;
        this.cardService = new CardService();
        initCache();
    }

    // ---------- Init Player ----------
    public Player createDefaultPlayerFromParams() {
        GameParameters p = getGameParameters();

        // Startenergie ist zugleich das Maximum
        int energyMax = p.getPlayerStartEnergy();
        int energyStart = p.getPlayerStartEnergy();

        int stressMax = p.getPlayerStressLimit();
        int stressStart = 0;

        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, energyMax, energyStart),
                new ResourcePlayer(ResourceType.STRESS, stressMax, stressStart)
        );
    }

    public Player createAndInitPlayer(String name) {
        Player p = createDefaultPlayerFromParams();
        p.setPlayerId(UUID.randomUUID().toString());
        p.setPlayerName(name != null ? name.trim() : null);
        logPlayerHandshake(p.getPlayerId(), p.getPlayerName());
        logPlayerSnapshot(p);
        return p;
    }

    public void initializePlayerSkillsForField(Player p) {
        try {
            List<Skill> skills = getSkillsForPlayer(p);
            p.setSkillSet(skills.toArray(new Skill[0]));
            logPlayerSkillsInitialized(p, skills);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize player skills", e);
        }
    }

    public Deck<PlayerCard> buildPlayerCardDeckForRound(GameContext ctx, long seed) {
        EnumSet<CardPhaseType> phases = ctx.getActiveCardPhasesForRound();
        List<PlayerCard> pool = getAllPlayerCards().stream()
                .filter(c -> hasAnyPhase(c.getCardPhaseType(), phases))
                .toList();

        logDeckBuild("PLAYER", phases);

        return new DeckBuilder<>(pool, seed)
                .apply(getGameParameters())
                .allowDuplicates(true)
                .buildShuffled();
    }

    public Deck<BossCard> buildBossCardDeckForRound(GameContext ctx, long seed) {
        EnumSet<CardPhaseType> phases = ctx.getActiveCardPhasesForRound();
        List<BossCard> pool = getAllBossCards().stream()
                .filter(c -> hasAnyPhase(c.getCardPhaseType(), phases))
                .toList();

        logDeckBuild("BOSS", phases);

        return new DeckBuilder<>(pool, seed)
                .apply(getGameParameters())
                .limit(Math.max(1, getGameParameters().getBossMaxActiveCards() * 10))
                .allowDuplicates(true)
                .buildShuffled();
    }

    public void playPlayerCard(PlayerCard card, GameContext ctx) {
        cardService.play(card, ctx, moduleService, LearnSource.PLAYER);
    }

    public void playBossCard(BossCard card, GameContext ctx, String playerId) {
        if (card == null) return;
        cardService.playImmediateCardLike(card, ctx, playerId, moduleService, LearnSource.BOSS);
    }

    public boolean chooseFieldOfStudyById(Player player, String fieldId) {
        if (player == null || fieldId == null) return false;
        if (fieldOfStudyList == null) return false;

        FieldOfStudy selected = fieldOfStudyList.stream()
                .filter(fos -> fos.getFieldOfStudyId().equals(fieldId))
                .findFirst()
                .orElse(null);
        if (selected != null) {
            player.setFieldOfStudy(selected);
            if (this.moduleService == null
                    || !Objects.equals(this.moduleService.getFieldOfStudyId(), fieldId)) {
                this.moduleService = new ModuleService(repo, fieldId, getGameParameters());
            }
            initializePlayerSkillsForField(player);
            logFieldOfStudySelection(player, selected);
            return true;
        }
        return false;
    }

    public Map<String,Integer> finalizeCharacteristicsAndApply(String playerId, Player player) throws SQLException {
        Map<String,Integer> deltas = previewSkillDeltas(playerId);
        if (deltas.isEmpty()) return deltas;

        for (Map.Entry<String,Integer> e : deltas.entrySet()) {
            String skillId = e.getKey();
            int delta = e.getValue();
            Skill s = player.getSkillById(skillId);
            if (s != null) {
                player.addSkillPoints(skillId, delta);
            } else {
                System.out.println("[Info] Trait-Delta verschoben (Skill noch nicht freigeschaltet): "
                        + skillId + " (+" + delta + ")");
            }
        }
        return deltas;
    }

    private void ensureBonusesLoaded() throws SQLException {
        if (bonusByCharTrait == null) bonusByCharTrait = repo.loadAllCharTraitSkillBonuses();
    }

    public Map<String,Integer> previewSkillDeltas(String playerId) throws SQLException {
        ensureBonusesLoaded();
        Map<String,Integer> deltas = new HashMap<>();
        Map<String,Integer> ratings = characteristicStarsCache.getOrDefault(playerId, Map.of());

        for (Map.Entry<String,Integer> e : ratings.entrySet()) {
            String traitId = e.getKey();
            int stars = e.getValue();
            if (stars <= 0) continue; // 0 = nicht gewählt

            for (CharTraitSkillBonus b : bonusByCharTrait.getOrDefault(traitId, List.of())) {
                int clampedStars = b.clamp(stars);
                int deltaPerStar  = b.perStar();
                int delta = clampedStars * deltaPerStar;

                switch (b.operator) {
                    case ADDITION    -> deltas.merge(b.skillId,  delta, Integer::sum);
                    case SUBTRACTION -> deltas.merge(b.skillId, -delta, Integer::sum);
                    default -> { /* Mult/Div hier bewusst ignoriert */ }
                }
            }
        }
        return deltas;
    }

    public static final class SkillPreview {
        public final Skill skill;
        public final int delta;
        public SkillPreview(Skill skill, int delta) { this.skill = skill; this.delta = delta; }
    }

    public Map<SkillType, List<SkillPreview>> previewSkillDeltasGrouped(String playerId) throws SQLException {
        Map<String,Integer> deltas = previewSkillDeltas(playerId);
        List<Skill> all = getAllSkills();

        Map<String, Skill> byId = new HashMap<>();
        for (Skill s : all) byId.put(s.getSkillId(), s);

        Map<SkillType, List<SkillPreview>> grouped = new EnumMap<>(SkillType.class);
        for (Map.Entry<String,Integer> e : deltas.entrySet()) {
            Skill s = byId.get(e.getKey());
            if (s == null) continue;
            grouped.computeIfAbsent(s.getType(), k -> new ArrayList<>())
                    .add(new SkillPreview(s, e.getValue()));
        }
        return grouped;
    }

    public List<String> listFailedModuleIds(String playerId) {
        List<String> out = new ArrayList<>();
        List<String> enrolled = listEnrolledModuleIds(playerId);
        if (enrolled == null || enrolled.isEmpty()) return out;
        for (String mid : enrolled) {
            ModuleState st = getModuleState(playerId, mid);
            if (st == ModuleState.FAILED) out.add(mid);
        }
        return out;
    }


    // ---------- CardGame ----------
    public void initializeNewSession(Player player, long seed) {
        Objects.requireNonNull(player, "player");
        this.ctx = new GameContext(player, seed);
        this.semesterManager = new SemesterManager(this);
        this.turnManager = semesterManager.getTurnManager();
    }

    public void enrollModulesForSemester(String playerId, List<String> moduleIds, Player player) {
        if (moduleIds == null || moduleIds.isEmpty()) return;
        requireModuleServiceReady();
        for (String mid : moduleIds) {
            try {
                moduleService.enroll(playerId, mid, player);
            } catch (Exception ex) {
                System.out.println("[Warn] enroll(" + mid + ") skipped: " + ex.getMessage());
            }
        }
    }

    public List<String> getSemesterModuleIds() {
        if (ctx == null) return List.of();
        return ctx.getSemesterModuleIds();
    }

    public void startLectureBlock(int index) {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt. initNewGame zuerst aufrufen.");
        ctx.setRoundPhase(RoundPhaseType.LECTURE_PERIOD);
        long seed = ctx.getSemesterSeed() + (index == 1 ? 111L : 222L);
        semesterManager.startLectureBlock(ctx, seed);
    }

    public void resetLectureProgress() {
        if (ctx == null) return;
        semesterManager.resetLectureProgress(ctx);
    }

    public void endLectureBlock() {
        if (ctx == null) return;
        semesterManager.endLectureBlock(ctx);
    }

    public void beginExamPhase() {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt. initNewGame zuerst aufrufen.");
        long seed = ctx.getSemesterSeed() * 37L + 7L;
        semesterManager.beginExamPhase(ctx, seed);
    }

    public void registerExams(List<String> moduleIds) {
        if (ctx == null) return;
        semesterManager.registerExams(ctx, moduleIds);
    }

    public void evaluateAllRegisteredExams() {
        if (ctx == null) return;
        semesterManager.evaluateAllRegisteredExams(ctx);
    }

    public void startLectureFreeBlock(List<String> targetModuleIds) {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt. initNewGame zuerst aufrufen.");
        long seed = ctx.getSemesterSeed() * 13L + 5L;
        semesterManager.startLectureFreeBlock(ctx, targetModuleIds, seed);
    }

    public void beginRepeatExamPhase(List<String> moduleIds) {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt. initNewGame zuerst aufrufen.");
        long seed = ctx.getSemesterSeed() * 17L + 9L;
        semesterManager.beginRepeatExamPhase(ctx, moduleIds, seed);
    }

    public void endCurrentPhase() {
        if (ctx == null || turnManager == null) return;
        turnManager.endPhase(ctx);
    }

    public void nextSemester() {
        if (ctx == null) return;
        semesterManager.incrementSemester(ctx);
    }

    public void beginTurn() {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager missing.");
        turnManager.beginTurn(ctx);
    }

    public void playSelectedInOrder(List<Integer> indexOrder) {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager fehlt.");
        turnManager.playSelectedInOrder(ctx, indexOrder);
    }

    public TurnResult endTurnWithKeep(List<Integer> keepIndicesFromUnplayed) {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager fehlt.");
        TurnResult tr = turnManager.endTurnWithKeep(ctx, keepIndicesFromUnplayed);
        ctx.maybeExpireTempEnergyAtEndOfTurn();
        ctx.tickAndExpireStressModsAtEndOfTurn();
        return tr;
    }

    public TurnResult runSingleTurn() {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager fehlt.");
        return turnManager.runSingleTurn(ctx);
    }

    public RoundPhaseType getRoundPhase() {
        return (ctx != null ? ctx.getRoundPhase() : null);
    }

    public int getCurrentTurnNumber() {
        return (turnManager != null ? turnManager.getTurnCounter() : 0);
    }

    public Player getCurrentPlayer() {
        return (ctx != null ? ctx.getPlayer() : null);
    }

    public List<PlayerCard> getCurrentHand() {
        return (turnManager != null ? turnManager.getCurrentHand() : List.of());
    }
    public List<PlayerCard> getLastPlayedPlayerCards() {
        return (turnManager != null ? turnManager.getLastPlayed() : List.of());
    }
    public List<PlayerCard> getLastUnplayedPlayerCards() {
        return (turnManager != null ? turnManager.getLastUnplayed() : List.of());
    }
    public List<PlayerCard> getCarryOverKeptCards() {
        return (turnManager != null ? turnManager.getCarryOverKept() : List.of());
    }
    public List<BossCard> getLastBossPlayed() {
        return (turnManager != null ? turnManager.getLastBossPlayed() : List.of());
    }

    public Map<String,Integer> getLectureProgressSnapshot() {
        return (ctx != null ? ctx.getLectureProgressSnapshot() : Map.of());
    }

    public Map<String,Integer> getLectureMinibossRequiredByModule() {
        if (ctx == null) return Map.of();
        List<String> ids = ctx.getSemesterModuleIds();
        if (ids == null || ids.isEmpty()) return Map.of();

        String pid = getCurrentPlayerId();
        Player p = ctx.getPlayer();
        Map<String,Integer> out = new LinkedHashMap<>();
        for (String mid : ids) {
            int req = moduleGetMinibossRequiredLearning(pid, mid, p);
            out.put(mid, req);
        }
        return out;
    }

    public List<String> listRegisteredModuleIds(String playerId) {
        requireModuleServiceReady();
        return moduleService.listRegisteredModuleIds(playerId);
    }

    public Map<String,Integer> getExamCurrentProgressByModule() {
        Map<String,int[]> both = getExamProgressAndRequiredByModule();
        if (both.isEmpty()) return Map.of();
        Map<String,Integer> cur = new LinkedHashMap<>();
        for (var e : both.entrySet()) cur.put(e.getKey(), e.getValue()[0]);
        return cur;
    }

    public Map<String,Integer> getExamRequiredByModule() {
        Map<String,int[]> both = getExamProgressAndRequiredByModule();
        if (both.isEmpty()) return Map.of();
        Map<String,Integer> req = new LinkedHashMap<>();
        for (var e : both.entrySet()) req.put(e.getKey(), e.getValue()[1]);
        return req;
    }

    public Map<String,Integer> getLastPlayerLearnBreakdown() {
        return (turnManager != null ? turnManager.getLastPlayerLearnBreakdown() : Map.of());
    }
    public Map<String,Integer> getLastBossLearnBreakdown() {
        return (turnManager != null ? turnManager.getLastBossLearnBreakdown() : Map.of());
    }
    public List<String> getLastPlayerChoiceNotes() {
        return (turnManager != null ? turnManager.getLastPlayerChoiceNotes() : List.of());
    }
    public List<String> getLastBossChoiceNotes() {
        return (turnManager != null ? turnManager.getLastBossChoiceNotes() : List.of());
    }

    public List<BossCard> getActiveEventCardsPlaceholder() {
        return List.of(); // TODO for now Placeholder
    }


    // ---------- Getter & Setter ----------
    public String getCurrentPlayerId() {
        return (ctx != null && ctx.getPlayer() != null)
                ? ctx.getPlayer().getPlayerId()
                : null;
    }
    public GameParameters getGameParameters() {
        return gameParameters;
    }

    public List<PlayerCard> getAllPlayerCards() {
        return playerCardCache == null ? List.of() : playerCardCache.getAllCards();
    }
    public List<PlayerCard> getPlayerCardsForPhase(CardPhaseType phase) {
        return playerCardCache == null ? List.of() : playerCardCache.getCardsByPhase(phase);
    }
    public List<BossCard> getAllBossCards() {
        return bossCardCache == null ? List.of() : bossCardCache.getAllCards();
    }
    public List<BossCard> getBossCardsForPhase(CardPhaseType phase) {
        return bossCardCache == null ? List.of() : bossCardCache.getCardsByPhase(phase);
    }

    public List<FieldOfStudy> getAllFieldOfStudy() {
        return fieldOfStudyList == null ? List.of() : List.copyOf(fieldOfStudyList);
    }
    public List<Characteristic> getAllCharacteristics() throws SQLException {
        return repo.loadAllCharacteristics();
    }
    public List<Skill> getAllSkills() throws SQLException {
        return repo.loadAllSkills();
    }
    public ModuleState getModuleState(String playerId, String moduleId) {
        requireModuleServiceReady();
        return moduleService.getState(playerId, moduleId);
    }
    public Map<String,Integer> moduleGetSkillRewardsForModule(String moduleId) {
        requireModuleServiceReady();
        return moduleService.getSkillRewardsForModule(moduleId);
    }

    public int getModuleAttemptsOrZero(String playerId, String moduleId) {
        requireModuleServiceReady();
        return moduleService.getAttemptsOrZero(playerId, moduleId);
    }

    /**
     * Stores a star rating in the in-memory cache (clamped to {@code 0..3}).
     * {@code 0} means “not selected”.
     */
    public void setCharacteristicStarsInCache(String playerId, String characteristicId, int stars) {
        int clamped = Clamp.clampToRange(stars, 0, 3); // 0..3; 0 = nicht gewählt
        characteristicStarsCache
                .computeIfAbsent(playerId, k -> new HashMap<>())
                .put(characteristicId, clamped);
    }

    /** Returns an unmodifiable view of the current star ratings for a player. */
    public Map<String,Integer> getCharacteristicStarsForPlayer(String playerId) {
        return Collections.unmodifiableMap(
                characteristicStarsCache.getOrDefault(playerId, Map.of()));
    }

    /** Groups all known skills by {@link SkillType}. */
    public Map<SkillType, List<Skill>> getSkillsGroupedByType() throws SQLException {
        List<Skill> all = getAllSkills();
        Map<SkillType, List<Skill>> grouped = new EnumMap<>(SkillType.class);
        for (Skill s : all) {
            grouped.computeIfAbsent(s.getType(), k -> new ArrayList<>()).add(s);
        }
        return grouped;
    }

    /**
     * Returns subject-specific skills for the given field of study.
     * Returns an empty list if {@code fieldId} is null/blank.
     *
     * @param fieldId field_of_study_id
     * @return subject-specific skills
     * @throws SQLException on database errors
     */
    public List<Skill> getSubjectSpecificSkillsForFieldOfStudy(String fieldId) throws SQLException {
        if (fieldId == null || fieldId.isBlank()) return List.of();
        return repo.loadSubjectSpecificSkillsForFieldOfStudy(fieldId);
    }

    /**
     * Returns interdisciplinary skills plus subject-specific skills for the field.
     * Returns an empty list if {@code fieldId} is null/blank.
     *
     * @param fieldId field_of_study_id
     * @return combined list of relevant skills
     * @throws SQLException on database errors
     */
    public List<Skill> getSkillsForFieldOfStudyIncludingInterdisciplinary(String fieldId) throws SQLException {
        if (fieldId == null || fieldId.isBlank()) return List.of();
        return repo.loadSkillsForFieldOfStudyIncludingInterdisciplinary(fieldId);
    }

    /**
     * Returns subject-specific skills for the player's field of study.
     * Returns an empty list if the player or its field is not set.
     *
     * @param p player
     * @return subject-specific skills for the player's field
     * @throws SQLException on database errors
     */
    public List<Skill> getSubjectSpecificSkillsForPlayer(Player p) throws SQLException {
        if (p == null || p.getFieldOfStudy() == null) return List.of();
        return getSubjectSpecificSkillsForFieldOfStudy(p.getFieldOfStudy().getFieldOfStudyId());
    }

    /**
     * Returns interdisciplinary plus subject-specific skills for the player's field.
     * Falls back to all skills if the player or its field is not set.
     *
     * @param p player
     * @return relevant skills for the player
     * @throws SQLException on database errors
     */
    public List<Skill> getSkillsForPlayer(Player p) throws SQLException {
        if (p == null || p.getFieldOfStudy() == null) return getAllSkills(); // Fallback
        return getSkillsForFieldOfStudyIncludingInterdisciplinary(p.getFieldOfStudy().getFieldOfStudyId());
    }

    /**
     * Returns the cached skill–bonus mappings for the given characteristic.
     * <p>
     * Ensures the bonus mapping cache is initialized from the database on first use.
     * The returned list is <em>unmodifiable</em>; attempts to modify it will throw
     * {@link java.lang.UnsupportedOperationException}.
     * </p>
     *
     * @param characteristicId the characteristic identifier (e.g. {@code character_trait_id});
     *                         if {@code null} or unknown, an empty list is returned
     * @return an unmodifiable list of {@link CharTraitSkillBonus}; never {@code null}
     * @throws SQLException if loading the bonus mappings from the database fails
     * @see CharTraitSkillBonus
     */
    public List<CharTraitSkillBonus> getBonusesForCharacteristic(String characteristicId) throws SQLException {
        ensureBonusesLoaded();
        List<CharTraitSkillBonus> list = bonusByCharTrait.getOrDefault(characteristicId, List.of());
        return List.copyOf(list);
    }

    /**
     * Loads the credit point requirements per curriculum area for the given field of study.
     *
     * @param fieldId identifier of the field of study
     * @return list of area-specific credit requirements
     * @throws SQLException on database errors
     */
    public List<CurriculumStorage.AreaRequirementRow> getCreditRequirementsByArea(String fieldId) throws SQLException {
        return repo.loadCreditRequirementsByArea(fieldId);
    }

    /**
     * Loads all modules grouped by curriculum type and area for the given field of study,
     * ordered according to the defined curriculum structure.
     *
     * @param fieldId identifier of the field of study
     * @return ordered list of modules by curriculum type and area
     * @throws SQLException on database errors
     */
    public List<CurriculumStorage.TypeAreaModuleRow> getTypeAreaModulesOrdered(String fieldId) throws SQLException {
        return repo.loadTypeAreaModulesOrdered(fieldId);
    }

    public Map<String,Integer> getEarnedCreditsByArea(String playerId, String fieldId) throws SQLException {
        Map<String,Integer> earned = new LinkedHashMap<>();
        if (fieldId == null || moduleService == null) return earned;

        // Module --> (areaId, credits)
        List<CurriculumStorage.TypeAreaModuleRow> rows = getTypeAreaModulesOrdered(fieldId);

        Map<String, String> modToArea = new HashMap<>();
        Map<String, Integer> modToCredits = new HashMap<>();

        for (CurriculumStorage.TypeAreaModuleRow r : rows) {
            if (r.areaId != null) {
                earned.putIfAbsent(r.areaId, 0);
            }

            if (r.moduleId == null) continue;

            modToArea.put(r.moduleId, r.areaId);
            int credits = (r.moduleCredits != null) ? r.moduleCredits : 0;
            modToCredits.put(r.moduleId, credits);
        }

        // Für alle Module prüfen, ob PASSED, dann credits addieren
        for (Map.Entry<String,String> e : modToArea.entrySet()) {
            String mid    = e.getKey();
            String areaId = e.getValue();
            ModuleState st = moduleService.getState(playerId, mid);
            if (st == ModuleState.PASSED) {
                int add = modToCredits.getOrDefault(mid, 0);
                if (areaId != null) {
                    earned.merge(areaId, add, Integer::sum);
                }
            }
        }
        return earned;
    }

    public AggregatedPreview previewSelectedOrder(List<Integer> handIndices) {
        if (turnManager == null) return new AggregatedPreview(0,0,0,0);
        List<PlayerCard> hand = turnManager.getCurrentHand();
        if (hand == null || hand.isEmpty() || handIndices == null || handIndices.isEmpty()) {
            return new AggregatedPreview(0,0,0,0);
        }

        long lp = 0;
        int stress = 0;
        int energyMaxDelta = 0;
        int energyCost = 0;

        for (int idx : handIndices) {
            if (idx < 0 || idx >= hand.size()) continue;
            PlayerCard c = hand.get(idx);
            energyCost += Math.max(0, c.getEnergyConsumption());

            Effect[] effs = c.getCardEffect();
            if (effs == null) continue;

            for (var e : effs) {
                if (e == null) continue;
                int v = e.getEffectValue();
                OperatorType op = (e.getOperatorType() != null) ? e.getOperatorType() : OperatorType.ADDITION;

                switch (e.getAffectedResourceType()) {
                    case LEARN_PROGRESS -> lp = switch (op) {
                        case ADDITION       -> lp + v;
                        case SUBTRACTION    -> lp - v;
                        case MULTIPLICATION -> lp * v;
                        case DIVISION       -> (v == 0 ? lp : lp / v);
                        default             -> lp;
                    };
                    case STRESS -> {
                        stress = switch (op) {
                            case ADDITION       -> stress + v;
                            case SUBTRACTION    -> stress - v;
                            case MULTIPLICATION -> stress * v;
                            case DIVISION       -> (v == 0 ? stress : stress / v);
                            default             -> stress;
                        };
                    }
                    case ENERGY -> {
                        energyMaxDelta = switch (op) {
                            case ADDITION       -> energyMaxDelta + v;
                            case SUBTRACTION    -> energyMaxDelta - v;
                            case MULTIPLICATION -> energyMaxDelta * v;
                            case DIVISION       -> (v == 0 ? energyMaxDelta : energyMaxDelta / v);
                            default             -> energyMaxDelta;
                        };
                    }
                    default -> {}
                }
            }
        }
        return new AggregatedPreview(lp, stress, energyMaxDelta, energyCost);
    }



    // ---------- Private Helpers ----------
    private void initCache() {
        try {
            List<PlayerCard> allPlayers = repo.loadAllPlayerCards();
            this.playerCardCache = new CardCache<>(allPlayers);

            List<BossCard> allBoss = repo.loadAllBossCards();
            this.bossCardCache = new CardCache<>(allBoss);

            this.fieldOfStudyList = repo.loadAllFieldOfStudy();
            this.gameParameters = repo.loadAllGameParameters();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to load data", e);
        }
    }

    private void requireModuleServiceReady() {
        if (moduleService == null) {
            throw new IllegalStateException("ModuleService ist nicht initialisiert. "
                    + "Bitte zuerst ein Studienfach wählen (methodChooseFieldOfStudy).");
        }
    }

    private static boolean hasAnyPhase(CardPhaseType[] cps, EnumSet<CardPhaseType> active) {
        if (cps == null) return false;
        for (CardPhaseType cp : cps) if (active.contains(cp)) return true;
        return false;
    }

    private Map<String, int[]> getExamProgressAndRequiredByModule() {
        if (ctx == null) return Map.of();
        String pid = getCurrentPlayerId();
        Player p = ctx.getPlayer();
        List<String> regs = listRegisteredModuleIds(pid);
        if (regs == null || regs.isEmpty()) return Map.of();

        Map<String,int[]> out = new LinkedHashMap<>();
        for (String mid : regs) {
            int[] pr = moduleProgressAndRequired(pid, mid, p); // [current, required]
            out.put(mid, pr);
        }
        return out;
    }


    // ---------- Records ----------
    public static record AggregatedPreview(long learnProgress, int stressDelta, int energyMaxDelta, int energyCost) {}



    /** For UI / Console only after field of study is selected */
    public void moduleRegisterForExam(String playerId, String moduleId, Player player) {
        requireModuleServiceReady();
        moduleService.registerForExam(playerId, moduleId, player);
    }

    public int moduleGrantMinibossExamStartBonus(String playerId, String moduleId, Player player) {
        requireModuleServiceReady();
        return moduleService.grantMinibossExamStartBonus(playerId, moduleId, player);
    }

    public int moduleGetMinibossRequiredLearning(String playerId, String moduleId, Player player) {
        requireModuleServiceReady();
        return moduleService.getMinibossRequiredLearning(playerId, moduleId, player);
    }

    public ModuleService.ExamResult moduleEvaluate(String playerId, String moduleId, Player player,
                                                   ModuleService.ExamContext ctx) throws SQLException {
        Map<String,Integer> baselines = previewSkillDeltas(playerId);
        requireModuleServiceReady();
        return moduleService.evaluateExamResult(playerId, moduleId, ctx, player, baselines);
    }

    public int[] moduleProgressAndRequired(String playerId, String moduleId, Player player) {
        requireModuleServiceReady();
        return moduleService.getProgressAndRequired(playerId, moduleId, player);
    }

    public List<String> listEnrolledModuleIds(String playerId) {
        requireModuleServiceReady();
        return moduleService.listEnrolledModuleIds(playerId);
    }

    public boolean areAllRegisteredModulesComplete(String playerId, Player player) {
        requireModuleServiceReady();
        return moduleService.areAllRegisteredModulesComplete(playerId, player);
    }

    public boolean areAllSemesterModulesPrepared(String playerId, Player player, List<String> moduleIds, GameContext ctx) {
        if (moduleIds == null || moduleIds.isEmpty()) return false;
        Map<String,Integer> vl = (ctx != null) ? ctx.getLectureProgressSnapshot() : Map.of();

        for (String mid : moduleIds) {
            int need = moduleGetMinibossRequiredLearning(playerId, mid, player); // 0.75 etc. aus Params
            int have = vl.getOrDefault(mid, 0);
            if (have < need) return false;
        }
        return true;
    }







    // ---------- Console Information [Handshake and Logs] ----------
    public void logPlayerHandshake(String playerId, String name) {
        System.out.println("[INFO] Handshake --> OK (GUI --> GameService) | Playername = " + name + ", Player-UUID = " + playerId );
    }

    public void logPlayerSnapshot(Player p) {
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        ResourcePlayer s = p.get(ResourceType.STRESS);
        System.out.println("[INFO] Player snapshot" +
                        " | PlayerID: " + p.getPlayerId() +
                        " | Playername: " + p.getPlayerName() +
                        " | Current Energy: " + e.getCurrent() +
                        " | Max Energy: " + e.getMax() +
                        " | Current Stress: " + s.getCurrent() +
                        " | Max Stress: " + s.getMax());
    }

    public void logFieldOfStudySelection(Player p, FieldOfStudy fos) {
        System.out.println("[INFO] FieldOfStudy set"
                + " | PlayerID: " + (p != null ? p.getPlayerId() : "null")
                + " | Playername: " + (p != null ? p.getPlayerName() : "null")
                + " | FieldID: " + (fos != null ? fos.getFieldOfStudyId() : "null")
                + " | FieldName: " + (fos != null ? fos.getFieldOfStudyName() : "null"));
    }

    public void logPlayerSkillsInitialized(Player p, List<Skill> skills) {
        int total = (skills == null) ? 0 : skills.size();
        int subj = 0, inter = 0;
        if (skills != null) {
            for (Skill s : skills) {
                if (s.getType() == SkillType.SUBJECT_SPECIFIC) subj++;
                else if (s.getType() == SkillType.INTERDISCIPLINARY) inter++;
            }
        }
        String playerId = (p != null ? p.getPlayerId() : "null");
        String playerName = (p != null ? p.getPlayerName() : "null");
        String fieldId = (p != null && p.getFieldOfStudy() != null)
                ? p.getFieldOfStudy().getFieldOfStudyId() : "n/a";

        System.out.println("[INFO] Player skills initialized"
                + " | PlayerID: " + playerId
                + " | Playername: " + playerName
                + " | FieldID: " + fieldId
                + " | Total Skills: " + total
                + " | Subject-specific: " + subj
                + " | Interdisciplinary: " + inter);
    }

    private static void logDeckBuild(String kind, EnumSet<CardPhaseType> phases) {
        System.out.println("[Deck] Building " + kind + " deck for phases = " + phases);
    }


    // ---------- For ConsoleTestMethods ----------
    public ModuleService getModuleService() { return moduleService; }

    public Map<String,Integer> distributeLectureBufferCappedWithBreakdown(
            GameContext ctx, int pool, List<String> moduleIds, Random rng) {

        Map<String,Integer> bd = new LinkedHashMap<>();
        if (ctx == null || pool <= 0 || moduleIds == null || moduleIds.isEmpty()) return bd;

        final String pid = getCurrentPlayerId();
        final Random r = (rng != null ? rng : new Random());

        // capped & overflow distribution gegen Miniboss-Threshold in den VL-Puffer (GameContext)
        List<String> candidates = new ArrayList<>(moduleIds);
        while (pool > 0 && !candidates.isEmpty()) {
            int idx = r.nextInt(candidates.size());
            String mid = candidates.get(idx);

            int buffered = ctx.getLectureProgressSnapshot().getOrDefault(mid, 0);
            int required = moduleGetMinibossRequiredLearning(pid, mid, ctx.getPlayer());
            int remaining = Math.max(0, required - buffered);
            if (remaining <= 0) { candidates.remove(idx); continue; }

            // Hinweis: maxRandomChunk aktuell 4 (kann später in GameParameters wandern)
            int chunk = 1 + r.nextInt(Math.min(4, Math.max(1, pool)));
            int applied = Math.min(chunk, remaining);

            if (applied > 0) {
                ctx.addLectureProgress(mid, applied);
                bd.merge(mid, applied, Integer::sum);
                pool -= applied;
            }
            if (applied >= remaining) { candidates.remove(idx); }
        }
        return bd;
    }

    public void moduleApplyLearning(String playerId, String moduleId, Player player,
                                    OperatorType op, int value) {
        requireModuleServiceReady();
        moduleService.applyLearning(playerId, moduleId, player, op, value);
    }

    public GameContext getCurrentContext() {
        return ctx;
    }



    // ---------- For ConsolePlaythrough ----------

}