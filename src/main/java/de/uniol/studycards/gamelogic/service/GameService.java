package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.storage.CurriculumStorage;
import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.InterfaceGameService;
import de.uniol.studycards.gamelogic.cache.CardCache;
import de.uniol.studycards.gamelogic.common.Clamp;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.card.deck.DeckBuilder;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.effect.*;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;

import java.sql.SQLException;
import java.util.*;


/**
 * Facade for gameplay operations used by the UI layer.
 * <p>
 * Design notes:
 * <ul>
 *   <li><strong>Read-only DB:</strong> all data is read via {@link DataRepository}; no writes.</li>
 *   <li><strong>Caching:</strong> cards and fields of study are cached in memory;
 *       player-specific star selections are kept in {@code characteristicStarsCache}.</li>
 *   <li><strong>Bonuses:</strong> trait→skill bonus mappings are loaded lazily on first use.</li>
 *   <li><strong>Stars:</strong> valid range is {@code 0..3}; {@code 0} means “not selected” and is ignored.</li>
 * </ul>
 */
public class GameService implements InterfaceGameService {
    private final DataRepository repo;
    private GameParameters gameParameters;
    private CardCache cardCache;
    private List<FieldOfStudy> fieldOfStudyList;
    private CharacteristicService charService;
    private final Map<String, Map<String,Integer>> characteristicStarsCache = new HashMap<>();
    private Map<String, List<CharTraitSkillBonus>> bonusByCharTrait;
    private ModuleService moduleService;

    /**
     * Creates the service and initializes in-memory caches from the repository.
     * @throws RuntimeException if initial loading fails
     */
    public GameService(DataRepository repo) {
        this.repo = repo;
        initCache();
    }

    /** Returns all characteristics from the repository. */
    public List<Characteristic> listCharacteristics() throws SQLException {
        return repo.loadAllCharacteristics();
    }

    /**
     * Loads cards and fields of study into in-memory caches.
     * Called from the constructor; re-run only if a full refresh is needed.
     * @throws RuntimeException if any SQL error occurs
     */
    private void initCache() {
        try {
            List<PlayerCard> all = repo.loadAllPlayerCards();
            this.cardCache = new CardCache(all);
            this.fieldOfStudyList = repo.loadAllFieldOfStudy();
            this.gameParameters = repo.loadAllGameParameters();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to load data", e);
        }
    }

    /**
     * Creates a default player instance using the configured game parameters.
     * Initializes energy and stress values based on the defaults:
     * - Energy starts at the configured start value and also defines the maximum.
     * - Stress starts at 0 with a configurable maximum limit.
     *
     * @return new player with default energy and stress resources
     */
    public Player createDefaultPlayerFromParams() {
        GameParameters p = getGameParameters();

        // Annahme: Startenergie ist zugleich das Maximum (solange es keinen eigenen Max-Param gibt)
        int energyMax = p.getPlayerStartEnergy();
        int energyStart = p.getPlayerStartEnergy();

        int stressMax = p.getPlayerStressLimit();
        int stressStart = 0;

        return new Player(
                new ResourcePlayer(ResourceType.ENERGY, energyMax, energyStart),
                new ResourcePlayer(ResourceType.STRESS, stressMax, stressStart)
        );
    }

    /**
     * Builds a shuffled deck for the given phase from the cached card pool.
     * @param phase phase filter for the card pool
     * @param seed  RNG seed for deterministic shuffles
     * @return shuffled deck
     */
    public Deck buildDeckForPhase(CardPhaseType phase, long seed) {
        List<PlayerCard> pool = cardCache.getByPhase(phase);
        GameParameters p = getGameParameters();
        return new DeckBuilder(pool, seed)
                .apply(getGameParameters())
                .allowDuplicates(true)
                .buildShuffled();
    }

    /**
     * Plays a card in the given context:
     * checks conditions, resolves choice groups and effects (restricted to player resources for now),
     * schedules delayed effects, and evaluates event triggers.
     * <p><em>Implementation note:</em> Non-player effects are skipped until the module system is in place.</p>
     */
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

    /**
     * Applies the effect only if it targets a player resource (ENERGY or STRESS).
     * Non-player effects are currently skipped.
     */
    // Only for now, because module logic with learn progress is not implemented
    private void applyIfPlayerEffect(Effect eff, GameContext ctx) {
        if (eff == null) return;
        switch (eff.getAffectedResourceType()) {
            case ENERGY, STRESS -> eff.applyEffect(ctx.getPlayer());
            case LEARN_PROGRESS -> {
                String mid = ctx.getActiveModuleId();
                if (mid != null) {
                    int pts = eff.getEffectValue();
                    moduleService.applyLearning(/*playerId*/ "dummy", mid, pts);
                } else {
                    System.out.println("[Info] LEARN_PROGRESS ohne aktives Modul ignoriert.");
                }
            }
            default -> System.out.println("[Info] Skipping non-player resource effect: " + eff.getAffectedResourceType());
        }
    }

    /**
     * Selects the player's field of study by ID using the cached list.
     * @return {@code true} if a matching field was found and set
     */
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

    /**
     * Computes skill deltas from the cached star ratings and applies them to the given player.
     * Skill values are clamped inside the {@code Player/Skill} logic.
     *
     * @return a map of {@code skillId → applied delta}
     * @throws SQLException if bonus mappings could not be loaded
     */
    public Map<String,Integer> finalizeCharacteristicsAndApply(String playerId, Player player) throws SQLException {
        Map<String,Integer> deltas = previewSkillDeltas(playerId);
        for (Map.Entry<String,Integer> e : deltas.entrySet()) {
            player.addSkillPoints(e.getKey(), e.getValue());
        }
        return deltas;
    }

    /** Ensures trait→skill bonuses are loaded into memory. */
    private void ensureBonusesLoaded() throws SQLException {
        if (bonusByCharTrait == null) bonusByCharTrait = repo.loadAllCharTraitSkillBonuses();
    }

    /**
     * Computes the skill deltas for the given player based on in-memory star selections.
     * <ul>
     *   <li>Stars {@code 0} are ignored.</li>
     *   <li>Per mapping, stars are clamped via {@code CharTraitSkillBonus.clamp(stars)}.</li>
     *   <li>Only ADDITION/SUBTRACTION are applied; other operators are ignored here.</li>
     * </ul>
     *
     * @return map of {@code skillId → delta} (can be negative)
     * @throws SQLException if bonus mappings could not be loaded
     */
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

    /** Lightweight DTO for previewing deltas alongside skill metadata. */
    public static final class SkillPreview {
        public final Skill skill;
        public final int delta;
        public SkillPreview(Skill skill, int delta) { this.skill = skill; this.delta = delta; }
    }

    /**
     * Groups the computed deltas by {@link SkillType} for UI consumption.
     * Skills without deltas are omitted in this view.
     */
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

    // Getter & Setter
    public GameParameters getGameParameters() {
        return gameParameters;
    }

    public List<PlayerCard> getAllPlayerCards() {
        return cardCache.getAllPlayerCards();
    }
    public List<PlayerCard> getPlayerCardsForPhase(CardPhaseType phase) {
        return cardCache.getByPhase(phase);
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
    public List<CurriculumStorage.TypeAreaModuleRow> getTypeAreaModulesOrdered(String fieldId) throws java.sql.SQLException {
        return repo.loadTypeAreaModulesOrdered(fieldId);
    }
}