package de.uniol.studycards.datastorage;

import de.uniol.studycards.datastorage.storage.*;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumArea;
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

    public GameParameters  loadAllGameParameters() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            GameParameters  gp = gameParametersStorage.loadGameParameters(dbConnection);
            dbConnection.commit();
            return gp;
        }
    }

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
        try (Connection dbConnection = db.getConnection()) {
            List<BossCard> cards = cardStorage.loadBossCardsBasic(dbConnection);
            cardStorage.loadAndAttachEffectsBoss(dbConnection, cards);
            dbConnection.commit();
            return cards;
        }
    }

    public List<FieldOfStudy> loadAllFieldOfStudy() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<FieldOfStudy> list = fieldOfStudyStorage.loadFieldOfStudy(dbConnection);
            dbConnection.commit();
            return list;
        }
    }

    public List<Characteristic> loadAllCharacteristics() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<Characteristic> list = characteristicStorage.loadAllCharacteristics(dbConnection);
            dbConnection.commit();
            return list;
        }
    }

    public Map<String, List<CharTraitSkillBonus>> loadAllCharTraitSkillBonuses() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            Map<String, List<CharTraitSkillBonus>> map =
                    characteristicStorage.loadAllCharTraitSkillBonuses(dbConnection);
            dbConnection.commit();
            return map;
        }
    }

    public List<Skill> loadAllSkills() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<Skill> list = skillStorage.loadAllSkills(dbConnection);
            dbConnection.commit();
            return list;
        }
    }

    public List<Skill> loadSubjectSpecificSkillsForFieldOfStudy(String fieldId) throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<Skill> list = skillStorage.loadSubjectSpecificSkillsForFieldOfStudy(dbConnection, fieldId);
            dbConnection.commit();
            return list;
        }
    }

    public List<Skill> loadSkillsForFieldOfStudyIncludingInterdisciplinary(String fieldId) throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<Skill> list = skillStorage.loadSkillsForFieldOfStudyIncludingInterdisciplinary(dbConnection, fieldId);
            dbConnection.commit();
            return list;
        }
    }

    public List<Module> loadModulesForFieldOfStudy(String fieldId) throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<Module> list = moduleStorage.loadModulesForField(dbConnection, fieldId);
            dbConnection.commit();
            return list;
        }
    }

    public Map<String, Map<String, Integer>> loadSkillRewardsPerModule() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            Map<String, Map<String, Integer>> map = moduleSkillRewardStorage.loadSkillRewardsPerModule(dbConnection);
            dbConnection.commit();
            return map;
        }
    }

    public List<CurriculumArea> loadCurriculumAreas(String fieldId) throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<CurriculumArea> list = curriculumStorage.loadAreasWithModules(dbConnection, fieldId);
            dbConnection.commit();
            return list;
        }
    }
}
