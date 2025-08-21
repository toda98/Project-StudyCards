package de.uniol.studycards.gamelogic.service;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.gamelogic.GameContext;
import de.uniol.studycards.gamelogic.InterfaceGameService;
import de.uniol.studycards.gamelogic.cache.CardCache;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.card.deck.Deck;
import de.uniol.studycards.gamelogic.domain.card.deck.DeckBuilder;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.characteristic.CharacteristicRating;
import de.uniol.studycards.gamelogic.domain.effect.*;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;

import java.sql.SQLException;
import java.util.*;

public class GameService implements InterfaceGameService {
    private final DataRepository repo;
    private CardCache cardCache;
    private List<FieldOfStudy> fieldOfStudyList;
    private CharacteristicService charService;
    private final Map<String, Map<String,Integer>> characteristicStarsCache = new HashMap<>();
    private Map<String, List<CharTraitSkillBonus>> bonusByCharTrait;

    public GameService(DataRepository repo) {
        this.repo = repo;
        initCache();
    }

    public List<Characteristic> listCharacteristics() throws SQLException {
        return repo.loadAllCharacteristics();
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

    public Map<String,Integer> finalizeCharacteristicsAndApply(String playerId, Player player) throws SQLException {
        Map<String,Integer> deltas = previewSkillDeltas(playerId);
        for (var e : deltas.entrySet()) {
            player.addSkillPoints(e.getKey(), e.getValue());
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

        for (var e : ratings.entrySet()) {
            String traitId = e.getKey();
            int stars = e.getValue();
            if (stars <= 0) continue; // 0 = nicht gewählt

            for (CharTraitSkillBonus b : bonusByCharTrait.getOrDefault(traitId, List.of())) {
                int max = (b.valueMax != null ? b.valueMax : 3);
                int clampedStars = Math.max(b.valueMin, Math.min(max, stars));
                int perStar = (b.increments != null && b.increments > 0) ? b.increments : 1;

                int delta = clampedStars * perStar;
                if (b.operator == OperatorType.SUBTRACTION) delta = -delta;
                if (b.operator == OperatorType.ADDITION) {
                    deltas.merge(b.skillId, delta, Integer::sum);
                } else if (b.operator == OperatorType.SUBTRACTION) {
                    deltas.merge(b.skillId, delta, Integer::sum);
                } else {
                    // MULTIPLIKATION/DIVISION mit Sternen hier bewusst ignoriert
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

        // Index nach ID
        Map<String, Skill> byId = new HashMap<>();
        for (Skill s : all) byId.put(s.getSkillId(), s);

        Map<SkillType, List<SkillPreview>> grouped = new EnumMap<>(SkillType.class);
        for (var e : deltas.entrySet()) {
            Skill s = byId.get(e.getKey());
            if (s == null) continue;
            grouped.computeIfAbsent(s.getType(), k -> new ArrayList<>())
                    .add(new SkillPreview(s, e.getValue()));
        }
        // auch Skills ohne Delta (0) anzeigen? → hier weggelassen; bei Bedarf ergänzen
        return grouped;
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
    public List<Characteristic> getAllCharacteristics() throws SQLException {
        return repo.loadAllCharacteristics();
    }
    public List<Skill> getAllSkills() throws SQLException {
        return repo.loadAllSkills();
    }

    public void setCharacteristicStarsInCache(String playerId, String characteristicId, int stars) {
        int clamped = Math.max(0, Math.min(3, stars)); // 0..3; 0 = nicht gewählt
        characteristicStarsCache
                .computeIfAbsent(playerId, k -> new HashMap<>())
                .put(characteristicId, clamped);
    }

    public Map<String,Integer> getCharacteristicStarsForPlayer(String playerId) {
        return Collections.unmodifiableMap(
                characteristicStarsCache.getOrDefault(playerId, Map.of()));
    }

    public Map<SkillType, List<Skill>> getSkillsGroupedByType() throws SQLException {
        List<Skill> all = getAllSkills();
        Map<SkillType, List<Skill>> grouped = new EnumMap<>(SkillType.class);
        for (Skill s : all) {
            grouped.computeIfAbsent(s.getType(), k -> new ArrayList<>()).add(s);
        }
        return grouped;
    }

}