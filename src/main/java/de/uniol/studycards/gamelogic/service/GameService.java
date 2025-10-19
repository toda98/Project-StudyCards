package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.*;
import de.uniol.studycards.gamelogic.cache.CardCache;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumArea;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumModuleEntry;
import de.uniol.studycards.gamelogic.util.Clamp;
import de.uniol.studycards.gamelogic.util.GameLogger;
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

    private Map<String,Integer> lastPlayerBreakdownCache = Map.of();
    private Map<String,Integer> lastBossBreakdownCache   = Map.of();

    public GameService(DataRepository repo) {
        this.repo = repo;
        this.cardService = new CardService();
        initCache();
    }


    // ---------- Init Player ----------
    public void initializeNewSession(Player player, long seed) {
        Objects.requireNonNull(player, "player");
        this.ctx = new GameContext(player, seed);
        this.semesterManager = new SemesterManager(this);
        this.turnManager = semesterManager.getTurnManager();
    }

    public String createAndStartNewSession(String name, long seed) {
        Player p = createAndInitPlayer(name);
        initializeNewSession(p, seed);
        return p.getPlayerId();
    }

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
        GameLogger.logPlayerSnapshot(p);
        return p;
    }

    public void initializePlayerSkillsForField(Player p) {
        try {
            List<Skill> skills = getSkillsForPlayer(p);
            p.setSkillSet(skills.toArray(new Skill[0]));
            GameLogger.logPlayerSkillsInitialized(p, skills);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize player skills", e);
        }
    }

    public Deck<PlayerCard> buildPlayerCardDeckForRound(GameContext ctx, long seed) {
        EnumSet<CardPhaseType> phases = ctx.getActiveCardPhasesForRound();
        List<PlayerCard> pool = getAllPlayerCards().stream()
                .filter(c -> hasAnyPhase(c.getCardPhaseType(), phases))
                .toList();

        GameLogger.logDeckBuild("PLAYER", phases);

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

        GameLogger.logDeckBuild("BOSS", phases);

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

    public boolean chooseFieldOfStudyById(String fieldId) {
        if (fieldId == null || fieldId.isBlank()) return false;

        Player player = getCurrentPlayer();
        if (player == null) {
            throw new IllegalStateException("Kein aktueller Player vorhanden. Bitte zuerst eine Session starten.");
        }
        if (fieldOfStudyList == null || fieldOfStudyList.isEmpty()) return false;

        FieldOfStudy selected = fieldOfStudyList.stream()
                .filter(fos -> fieldId.equals(fos.getFieldOfStudyId()))
                .findFirst()
                .orElse(null);

        if (selected == null) return false;

        // Player updaten
        player.setFieldOfStudy(selected);

        // ModuleService für das gewählte Studienfach initialisieren/wechseln
        if (this.moduleService == null || !Objects.equals(this.moduleService.getFieldOfStudyId(), fieldId)) {
            this.moduleService = new ModuleService(repo, fieldId, getGameParameters());
        }

        // Skills passend zum Studienfach initialisieren
        initializePlayerSkillsForField(player);

        // Logging
        GameLogger.logFieldOfStudySelection(player, selected);
        return true;
    }

    public Map<String,Integer> finalizeCharacteristicsAndApply(String playerId) throws SQLException {
        if (playerId == null || playerId.isBlank()) return Map.of();

        Player player = getCurrentPlayer();
        if (player == null) {
            throw new IllegalStateException("Kein aktueller Player vorhanden. Bitte zuerst eine Session starten.");
        }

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

    public void requireModuleServiceReady() {
        if (moduleService == null) {
            throw new IllegalStateException("ModuleService ist nicht initialisiert. "
                    + "Bitte zuerst ein Studienfach wählen (methodChooseFieldOfStudy).");
        }
    }


    // ---------- CardGame ----------
    public int getEnergyCur() {
        Player p = getCurrentPlayer();
        if (p == null) return 0;
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        return (e != null ? e.getCurrent() : 0);
    }
    public int getEnergyMax() {
        Player p = getCurrentPlayer();
        if (p == null) return 0;
        ResourcePlayer e = p.get(ResourceType.ENERGY);
        return (e != null ? e.getMax() : 0);
    }
    public int getStressCur() {
        Player p = getCurrentPlayer();
        if (p == null) return 0;
        ResourcePlayer s = p.get(ResourceType.STRESS);
        return (s != null ? s.getCurrent() : 0);
    }
    public int getStressMax() {
        Player p = getCurrentPlayer();
        if (p == null) return 0;
        ResourcePlayer s = p.get(ResourceType.STRESS);
        return (s != null ? s.getMax() : 0);
    }

    public void enrollModulesForSemester(List<String> moduleIds) {
        if (semesterManager == null) {
            System.out.println("[Warn] SemesterManager not initialized – cannot enroll modules.");
            return;
        }
        String pid = getCurrentPlayerId();
        Player p   = getCurrentPlayer();
        semesterManager.enrollModulesForSemester(pid, moduleIds, p);
    }

    public List<String> getSemesterModuleIds() {
        if (ctx == null) return List.of();
        return ctx.getSemesterModuleIds();
    }

    public void startLectureBlock(int index) {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt. initNewGame zuerst aufrufen.");
        long seed = ctx.getSemesterSeed() + (index == 1 ? 111L : 222L);
        semesterManager.startLectureBlock(ctx, seed);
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

    public void beginTurn() {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager missing.");
        turnManager.beginTurn(ctx);
    }

    public boolean tryPlaySelectedInOrder(List<Integer> indexOrder) {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager fehlt.");
        return turnManager.tryPlaySelectedInOrder(ctx, indexOrder);
    }

    public TurnResult endTurnWithKeep(List<Integer> keepIndicesFromUnplayed) {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager fehlt.");
        TurnResult tr = turnManager.endTurnWithKeep(ctx, keepIndicesFromUnplayed);

        lastPlayerBreakdownCache = new LinkedHashMap<>(turnManager.getLastPlayerLearnBreakdown());
        lastBossBreakdownCache   = new LinkedHashMap<>(turnManager.getLastBossLearnBreakdown());

        // Turn-End: temporäre Mods ticken/ablaufen lassen
        ctx.expireEnergyMaxModsAtTurnEnd();
        ctx.tickAndExpireStressTicksAtTurnEnd();
        return tr;
    }

    public Map<String,Integer> getLectureProgressSnapshot() {
        return (ctx != null ? ctx.getLectureBufferSnapshot() : Map.of());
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
        for (Map.Entry<String, int[]> e : both.entrySet()) cur.put(e.getKey(), e.getValue()[0]);
        return cur;
    }

    public Map<String,Integer> getExamRequiredByModule() {
        Map<String,int[]> both = getExamProgressAndRequiredByModule();
        if (both.isEmpty()) return Map.of();
        Map<String,Integer> req = new LinkedHashMap<>();
        for (Map.Entry<String, int[]> e : both.entrySet()) req.put(e.getKey(), e.getValue()[1]);
        return req;
    }

    public Map<String,Integer> getLastPlayerLearnBreakdown() {
        return lastPlayerBreakdownCache;
    }

    public Map<String,Integer> getLastBossLearnBreakdown() {
        return lastBossBreakdownCache;
    }

    public void clearLastBreakdowns() {
        lastPlayerBreakdownCache = Map.of();
        lastBossBreakdownCache   = Map.of();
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

    public boolean areAllSemesterModulesPrepared() {
        if (ctx == null) return false;
        return areAllSemesterModulesPrepared(getCurrentPlayerId(), getCurrentPlayer(), ctx.getSemesterModuleIds(), ctx);
    }

    public boolean finalizePlayerActionAndMaybeSkipKeep() {
        if (ctx == null || turnManager == null) throw new IllegalStateException("Context/TurnManager fehlt.");
        boolean done = turnManager.finalizePlayerActionAndCheckEarlyDone(ctx);
        if (done) {
            lastPlayerBreakdownCache = new LinkedHashMap<>(turnManager.getLastPlayerLearnBreakdown());
            lastBossBreakdownCache   = new LinkedHashMap<>(turnManager.getLastBossLearnBreakdown());

            turnManager.commitEarlyTurnEndWithoutKeep(ctx);

            ctx.expireEnergyMaxModsAtTurnEnd();
            ctx.tickAndExpireStressTicksAtTurnEnd();
        }
        return done;
    }


    // ---------- ExamSelection ----------
    public PhaseTransitionType checkAndAdvancePhase() {
        GameContext ctx = getCurrentContext();
        if (ctx == null || ctx.getRoundPhase() == null) {
            return PhaseTransitionType.NONE;
        }
        return semesterManager.checkAndAdvancePhase(ctx);
    }

    public void skipRetakeAndAdvanceSemester() {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt.");
        long newSeed = System.currentTimeMillis();
        semesterManager.skipRetakeAndAdvanceSemester(ctx, newSeed);
    }

    public void startRetakeFlowWithFailedModules(List<String> failedModuleIds) {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt.");
        long seed = ctx.getSemesterSeed() * 19L + 11L;
        semesterManager.startRetakeFlow(ctx, failedModuleIds, seed);
    }

    public boolean hasFailedModules() {
        return !listFailedModuleIds(getCurrentPlayerId()).isEmpty();
    }

    public List<String> getRetakeCandidateModuleIds(String playerId) {
        if (playerId == null || playerId.isBlank()) return List.of();

        List<String> enrolled = listEnrolledModuleIds(playerId);
        List<String> registered = listRegisteredModuleIds(playerId);
        List<String> failed = listFailedModuleIds(playerId);

        if (enrolled == null || enrolled.isEmpty()) return List.of();
        if (registered == null) registered = List.of();

        LinkedHashSet<String> retake = new LinkedHashSet<>();
        if (failed != null) retake.addAll(failed);
        for (String mid : enrolled) {
            if (!registered.contains(mid)) {
                retake.add(mid);
            }
        }
        return new ArrayList<>(retake);
    }


    // ---------- Getter & Setter ----------
    public GameParameters getGameParameters() {
        return gameParameters;
    }
    public String getCurrentPlayerId() {
        return (ctx != null && ctx.getPlayer() != null)
                ? ctx.getPlayer().getPlayerId()
                : null;
    }

    public String getCurrentFieldOfStudyId() {
        Player p = getCurrentPlayer();
        if (p == null || p.getFieldOfStudy() == null) return null;
        return p.getFieldOfStudy().getFieldOfStudyId();
    }

    public List<Skill> getSkillsForCurrentPlayer() {
        Player p = getCurrentPlayer();
        if (p == null || p.getSkillSet() == null) return List.of();
        return Arrays.asList(p.getSkillSet());
    }
    public List<Skill> getSubjectSpecificSkillsForCurrentPlayer() {
        Player p = getCurrentPlayer();
        if (p == null || p.getSkillSet() == null) return List.of();
        List<Skill> all = Arrays.asList(p.getSkillSet());
        List<Skill> subject = new ArrayList<>();
        for (Skill s : all) {
            if (s != null && s.getType() == SkillType.SUBJECT_SPECIFIC) {
                subject.add(s);
            }
        }
        return subject;
    }

    public List<PlayerCard> getAllPlayerCards() {
        return playerCardCache == null ? List.of() : playerCardCache.getAllCards();
    }
    public List<BossCard> getAllBossCards() {
        return bossCardCache == null ? List.of() : bossCardCache.getAllCards();
    }

    public List<PlayerCard> getCurrentHand() {
        return (turnManager != null ? turnManager.getCurrentHand() : List.of());
    }
    public List<PlayerCard> getLastUnplayedPlayerCards() {
        return (turnManager != null ? turnManager.getLastUnplayed() : List.of());
    }
    public List<BossCard> getLastBossPlayed() {
        return (turnManager != null ? turnManager.getLastBossPlayed() : List.of());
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

    public int getCurrentSemester() {
        if (ctx == null) return 1;
        return ctx.getSemester();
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

    public int getModuleAttemptsOrZero(String playerId, String moduleId) {
        requireModuleServiceReady();
        return moduleService.getAttemptsOrZero(playerId, moduleId);
    }

    public void setCharacteristicStarsInCache(String playerId, String characteristicId, int stars) {
        int clamped = Clamp.clampToRange(stars, 0, 3); // 0..3; 0 = nicht gewählt
        characteristicStarsCache
                .computeIfAbsent(playerId, k -> new HashMap<>())
                .put(characteristicId, clamped);
    }

    public Map<String,Integer> getCharacteristicStarsForPlayer(String playerId) {
        return Collections.unmodifiableMap(
                characteristicStarsCache.getOrDefault(playerId, Map.of()));
    }

    public List<Skill> getSubjectSpecificSkillsForFieldOfStudy(String fieldId) throws SQLException {
        if (fieldId == null || fieldId.isBlank()) return List.of();
        return repo.loadSubjectSpecificSkillsForFieldOfStudy(fieldId);
    }

    public List<Skill> getSkillsForFieldOfStudyIncludingInterdisciplinary(String fieldId) throws SQLException {
        if (fieldId == null || fieldId.isBlank()) return List.of();
        return repo.loadSkillsForFieldOfStudyIncludingInterdisciplinary(fieldId);
    }

    public List<Skill> getSubjectSpecificSkillsForPlayer(Player p) throws SQLException {
        if (p == null || p.getFieldOfStudy() == null) return List.of();
        return getSubjectSpecificSkillsForFieldOfStudy(p.getFieldOfStudy().getFieldOfStudyId());
    }

    public List<Skill> getSkillsForPlayer(Player p) throws SQLException {
        if (p == null || p.getFieldOfStudy() == null) return getAllSkills(); // Fallback
        return getSkillsForFieldOfStudyIncludingInterdisciplinary(p.getFieldOfStudy().getFieldOfStudyId());
    }

    public List<CharTraitSkillBonus> getBonusesForCharacteristic(String characteristicId) throws SQLException {
        ensureBonusesLoaded();
        List<CharTraitSkillBonus> list = bonusByCharTrait.getOrDefault(characteristicId, List.of());
        return List.copyOf(list);
    }

    public List<CurriculumArea> getCurriculumAreas(String fieldId) throws SQLException {
        if (fieldId == null || fieldId.isBlank()) return List.of();
        return repo.loadCurriculumAreas(fieldId);
    }

    public Map<String,Integer> getEarnedCreditsByArea(String playerId, String fieldId) throws SQLException {
        Map<String,Integer> earned = new LinkedHashMap<>();
        if (fieldId == null || moduleService == null) return earned;

        List<CurriculumArea> areas = getCurriculumAreas(fieldId);
        for (CurriculumArea area : areas) {
            int sum = 0;
            for (CurriculumModuleEntry me : area.getModules()) {
                String mid = me.getModuleId();
                if (mid == null) continue;
                ModuleState st = moduleService.getState(playerId, mid);
                if (st == ModuleState.PASSED) {
                    int add = (me.getCredits() != null) ? me.getCredits() : 0;
                    sum += add;
                }
            }
            earned.put(area.getId(), sum);
        }
        return earned;
    }

    public Map<String,String> getModuleNameMapForField(String fieldId) throws SQLException {
        List<CurriculumArea> areas = getCurriculumAreas(fieldId);
        Map<String,String> out = new LinkedHashMap<>();
        for (CurriculumArea a : areas) {
            for (CurriculumModuleEntry m : a.getModules()) {
                if (m.getModuleId() != null && m.getModuleName() != null) {
                    out.putIfAbsent(m.getModuleId(), m.getModuleName());
                }
            }
        }
        return out;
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

            for (Effect e : effs) {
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

    public int getLectureBlockIndex(){
        return ctx.getLectureBlockIndex();
    }

    public ModuleService getModuleService() { return moduleService; }

    public GameContext getCurrentContext() {
        return ctx;
    }


    // ---------- Private Methods ----------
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

    private void ensureBonusesLoaded() throws SQLException {
        if (bonusByCharTrait == null) bonusByCharTrait = repo.loadAllCharTraitSkillBonuses();
    }


    // ---------- Records ----------
    public record AggregatedPreview(long learnProgress, int stressDelta, int energyMaxDelta, int energyCost) {}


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
        Map<String,Integer> vl = (ctx != null) ? ctx.getLectureBufferSnapshot() : Map.of();

        for (String mid : moduleIds) {
            if (!ctx.isLectureMinibossCleared(mid)) {
                int need = moduleGetMinibossRequiredLearning(playerId, mid, player);
                int have = vl.getOrDefault(mid, 0);
                if (have < need) return false;
            }
        }
        return true;
    }


    // ---------- For ConsoleTestMethods ----------
    public Map<String,Integer> distributeLectureBufferCappedWithBreakdown(
            GameContext ctx, int pool, List<String> moduleIds, Random rng) {

        if (ctx == null || pool <= 0 || moduleIds == null || moduleIds.isEmpty()) return Map.of();
        String pid = getCurrentPlayerId();
        Player p   = getCurrentPlayer();
        return moduleService.distributeLearnPool(ctx, pid, p, pool, moduleIds, rng, true);
    }

    public void moduleApplyLearning(String playerId, String moduleId, Player player,
                                    OperatorType op, int value) {
        requireModuleServiceReady();
        moduleService.addModuleLearning(playerId, moduleId, player, op, value);
    }


    // ---------- For ConsolePlaythrough ----------
    public void incrementSemester() {
        if (ctx == null) return;
        semesterManager.incrementSemester(ctx);
    }
    public void endCurrentPhase() {
        if (ctx == null || turnManager == null) return;
        turnManager.endPhase(ctx);
    }
    public void endLectureBlock() {
        if (ctx == null) return;
        semesterManager.endLectureBlock(ctx);
    }
    public void resetLectureProgress() {
        if (ctx == null) return;
        semesterManager.resetLectureProgress(ctx);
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
    public void enrollModulesForSemester(String playerId, List<String> moduleIds, Player player) {
        if (semesterManager == null) {
            System.out.println("[Warn] SemesterManager not initialized – cannot enroll modules.");
            return;
        }
        semesterManager.enrollModulesForSemester(playerId, moduleIds, player);
    }
    public void setSemesterModuleIds(List<String> moduleIds) {
        if (ctx == null) throw new IllegalStateException("GameContext fehlt. initializeNewSession(...) zuerst aufrufen.");
        if (moduleIds == null) moduleIds = List.of();
        ctx.setSemesterModuleIds(new ArrayList<>(moduleIds));
    }
}