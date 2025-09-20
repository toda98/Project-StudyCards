package de.uniol.studycards.datastorage;

import de.uniol.studycards.datastorage.storage.*;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.module.Module;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only repository that composes storage classes and exposes
 * convenience methods to load domain aggregates.
 * <p>
 * Each method opens a new JDBC connection via {@link DatabaseManager},
 * performs one or more read queries, commits the transaction, and
 * closes the connection (try-with-resources). No writes are performed.
 * </p>
 */
public class DataRepository {
    private final DatabaseManager db;
    private final GameParametersStorage gameParametersStorage;
    private final CardStorage cardStorage;
    private final FieldOfStudyStorage fieldOfStudyStorage;
    private final CharacteristicStorage characteristicStorage;
    private final SkillStorage skillStorage;
    private final ModuleStorage moduleStorage;
    private final ModuleSkillRewardStorage moduleSkillRewardStorage;
    private final CurriculumStorage curriculumStorage;

    /**
     * Creates a repository backed by the given database manager.
     */
    public DataRepository(DatabaseManager db) {
        this.db = db;
        this.gameParametersStorage = new GameParametersStorage();
        this.cardStorage = new CardStorage();
        this.fieldOfStudyStorage = new FieldOfStudyStorage();
        this.characteristicStorage = new CharacteristicStorage();
        this.skillStorage = new SkillStorage();
        this.moduleStorage = new ModuleStorage();
        this.moduleSkillRewardStorage = new ModuleSkillRewardStorage();
        this.curriculumStorage = new CurriculumStorage();
    }

    /**
     * Loads all default game parameters from the database.
     *
     * @return game parameters including configuration for player, cards, and rules
     * @throws SQLException on database access errors
     */
    public GameParameters  loadAllGameParameters() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            GameParameters  gp = gameParametersStorage.loadGameParameters(dbConnection);
            dbConnection.commit();
            return gp;
        }
    }

    /**
     * Loads all player cards and attaches effects and choice groups.
     *
     * @return list of fully populated {@link PlayerCard} objects
     * @throws SQLException if any read operation fails
     */
    public List<PlayerCard> loadAllPlayerCards() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<PlayerCard> playerCards = cardStorage.loadPlayerCardsBasic(dbConnection);
            cardStorage.loadAndAttachEffectsPlayer(dbConnection, playerCards);
            cardStorage.loadAndAttachChoiceGroupsPlayer(dbConnection, playerCards);
            dbConnection.commit();
            return playerCards;
        }
    }

    public List<BossCard> loadAllBossCards() throws SQLException {
        try (Connection c = db.getConnection()) {
            List<BossCard> cards = cardStorage.loadBossCardsBasic(c);
            cardStorage.loadAndAttachEffectsBoss(c, cards);
            c.commit();
            return cards;
        }
    }

    /**
     * Loads all fields of study ordered by name.
     *
     * @return list of {@link FieldOfStudy}
     * @throws SQLException if the query fails
     */
    public List<FieldOfStudy> loadAllFieldOfStudy() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<FieldOfStudy> list = fieldOfStudyStorage.loadFieldOfStudy(dbConnection);
            dbConnection.commit();
            return list;
        }
    }

    /**
     * Loads all characteristics.
     *
     * @return list of {@link Characteristic}
     * @throws SQLException if the query fails
     */
    public List<Characteristic> loadAllCharacteristics() throws SQLException {
        try (Connection c = db.getConnection()) {
            List<Characteristic> list = characteristicStorage.loadAllCharacteristics(c);
            c.commit();
            return list;
        }
    }

    /**
     * Loads the complete mapping of characteristic --> skill bonuses.
     * <p>
     * The returned map is keyed by {@code characteristic_id}. Database values
     * for {@code operator} must match {@link OperatorType} names.
     * Nullable columns ({@code value_max}, {@code increments}) are read via
     * {@link ResultSet#getObject(String)} to preserve nulls.
     * </p>
     *
     * @return map of characteristicId --> list of {@link CharTraitSkillBonus}
     * @throws SQLException if the query fails
     */
    public Map<String, List<CharTraitSkillBonus>> loadAllCharTraitSkillBonuses() throws SQLException {
        try (Connection c = db.getConnection()) {
            String sql = """
                SELECT character_trait_id, skill_id, operator, value_min, value_max, increments
                FROM character_trait_skill_bonus_map
            """;
            Map<String, List<CharTraitSkillBonus>> map = new HashMap<>();
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CharTraitSkillBonus b = new CharTraitSkillBonus(
                            rs.getString("character_trait_id"),
                            rs.getString("skill_id"),
                            OperatorType.valueOf(rs.getString("operator")),
                            rs.getInt("value_min"),
                            (Integer) rs.getObject("value_max"),
                            (Integer) rs.getObject("increments")
                    );
                    map.computeIfAbsent(b.characteristicId, k -> new ArrayList<>()).add(b);
                }
            }
            c.commit();
            return map;
        }
    }

    /**
     * Loads all skills joined with their types.
     *
     * @return list of {@link Skill}
     * @throws SQLException if the query fails
     */
    public List<Skill> loadAllSkills() throws SQLException {
        try (Connection c = db.getConnection()) {
            List<Skill> list = skillStorage.loadAllSkills(c);
            c.commit();
            return list;
        }
    }

    /**
     * Convenience wrapper to load subject-specific skills for a field of study.
     * Opens, commits, and closes its own connection.
     *
     * @param fieldId field_of_study_id
     * @return list of subject-specific skills
     * @throws SQLException on database errors
     */
    public List<Skill> loadSubjectSpecificSkillsForFieldOfStudy(String fieldId) throws SQLException {
        try (Connection c = db.getConnection()) {
            List<Skill> list = skillStorage.loadSubjectSpecificSkillsForFieldOfStudy(c, fieldId);
            c.commit();
            return list;
        }
    }

    /**
     * Convenience wrapper to load interdisciplinary plus subject-specific skills for a field.
     * Opens, commits, and closes its own connection.
     *
     * @param fieldId field_of_study_id
     * @return relevant skills for the field (interdisciplinary + subject-specific)
     * @throws SQLException on database errors
     */
    public List<Skill> loadSkillsForFieldOfStudyIncludingInterdisciplinary(String fieldId) throws SQLException {
        try (Connection c = db.getConnection()) {
            List<Skill> list = skillStorage.loadSkillsForFieldOfStudyIncludingInterdisciplinary(c, fieldId);
            c.commit();
            return list;
        }
    }

    /**
     * Loads all modules for a given field of study.
     *
     * @param fieldId identifier of the field of study
     * @return list of modules belonging to the field of study
     * @throws SQLException on database access errors
     */
    public List<Module> loadModulesForFieldOfStudy(String fieldId) throws SQLException {
        try (Connection c = db.getConnection()) {
            List<Module> list = moduleStorage.loadModulesForField(c, fieldId);
            c.commit();
            return list;
        }
    }

    /**
     * Loads skill rewards for each module.
     * The result is a nested map where the first key is the module ID,
     * the second key is the skill ID, and the value is the reward amount.
     *
     * @return mapping of modules to their skill rewards
     * @throws SQLException on database access errors
     */
    public Map<String, Map<String, Integer>> loadSkillRewardsPerModule() throws SQLException {
        try (Connection c = db.getConnection()) {
            Map<String, Map<String, Integer>> map = moduleSkillRewardStorage.loadSkillRewardsPerModule(c);
            c.commit();
            return map;
        }
    }

    /**
     * Loads the required credit points per curriculum area for a given field of study.
     *
     * @param fieldId identifier of the field of study
     * @return list of credit requirements grouped by curriculum area
     * @throws SQLException on database access errors
     */
    public List<CurriculumStorage.AreaRequirementRow> loadCreditRequirementsByArea(String fieldId) throws SQLException {
        try (Connection c = db.getConnection()) {
            List<CurriculumStorage.AreaRequirementRow> list = curriculumStorage.loadCreditRequirementsByArea(c, fieldId);
            c.commit();
            return list;
        }
    }

    /**
     * Loads all modules for a given field of study, grouped and ordered
     * by curriculum type and area.
     *
     * @param fieldId identifier of the field of study
     * @return ordered list of modules by curriculum type and area
     * @throws SQLException on database access errors
     */
    public List<CurriculumStorage.TypeAreaModuleRow> loadTypeAreaModulesOrdered(String fieldId) throws java.sql.SQLException {
        try (Connection c = db.getConnection()) {
            List<CurriculumStorage.TypeAreaModuleRow> list = curriculumStorage.loadTypeAreaModulesOrdered(c, fieldId);
            c.commit();
            return list;
        }
    }
}
