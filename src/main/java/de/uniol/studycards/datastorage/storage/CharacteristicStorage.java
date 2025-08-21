package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.effect.OperatorType;

import java.sql.*;
import java.util.*;

public class CharacteristicStorage {
    public List<Characteristic> loadAllCharacteristics(Connection c) throws SQLException {
        String sql = """
            SELECT character_trait_id, name, description
            FROM character_trait
            ORDER BY name
        """;

        List<Characteristic> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Characteristic(
                        rs.getString("character_trait_id"),
                        rs.getString("name"),
                        rs.getString("description")
                ));
            }
        }
        return list;
    }

    public List<CharTraitSkillBonus> loadCharTraitSkillBonuses(Connection c, String characteristicId) throws SQLException {
        String sql = """
            SELECT character_trait_id, skill_id, operator, value_min, value_max, increments
            FROM character_trait_skill_bonus_map
            WHERE character_trait_id = ?
        """;

        List<CharTraitSkillBonus> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, characteristicId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CharTraitSkillBonus(
                            rs.getString("character_trait_id"),
                            rs.getString("skill_id"),
                            OperatorType.valueOf(rs.getString("operator")),
                            rs.getInt("value_min"),
                            (Integer) rs.getObject("value_max"),
                            (Integer) rs.getObject("increments")
                    ));
                }
            }
        }
        return list;
    }
}
