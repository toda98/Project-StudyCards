package de.uniol.studycards.datastorage;

import de.uniol.studycards.datastorage.storage.CardStorage;
import de.uniol.studycards.datastorage.storage.CharacteristicStorage;
import de.uniol.studycards.datastorage.storage.FieldOfStudyStorage;
import de.uniol.studycards.datastorage.storage.SkillStorage;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.characteristic.CharacteristicRating;
import de.uniol.studycards.gamelogic.domain.effect.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataRepository {
    private final DatabaseManager db;
    private final CardStorage cardStorage;
    private final FieldOfStudyStorage fieldOfStudyStorage;
    private final CharacteristicStorage characteristicStorage;
    private final SkillStorage skillStorage;

    public DataRepository(DatabaseManager db) {
        this.db = db;
        this.cardStorage = new CardStorage();
        this.fieldOfStudyStorage = new FieldOfStudyStorage();
        this.characteristicStorage = new CharacteristicStorage();
        this.skillStorage = new SkillStorage();
    }

    public List<PlayerCard> loadAllPlayerCards() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<PlayerCard> playerCards = cardStorage.loadPlayerCardsBasic(dbConnection);
            cardStorage.loadAndAttachEffects(dbConnection, playerCards);
            cardStorage.loadAndAttachChoiceGroups(dbConnection, playerCards);
            dbConnection.commit();
            return playerCards;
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
        try (Connection c = db.getConnection()) {
            List<Characteristic> list = characteristicStorage.loadAllCharacteristics(c);
            c.commit();
            return list;
        }
    }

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

    public List<Skill> loadAllSkills() throws SQLException {
        try (Connection c = db.getConnection()) {
            List<Skill> list = skillStorage.loadAllSkills(c);
            c.commit();
            return list;
        }
    }
}
