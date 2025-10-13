package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.characteristic.CharTraitSkillBonus;
import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.common.OperatorType;

import java.sql.*;
import java.util.*;

/**
 * Read-only storage for characteristics and their skill-bonus mappings.
 */
public class CharacteristicStorage {

    /**
     * Loads all characteristics ordered by name.
     */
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

    /**
     * Loads all skill-bonus mappings for a given characteristic.
     * <p><em>Note:</em> {@code operator} must match {@link OperatorType} names exactly
     * (e.g., {@code "ADDITION"}). {@code value_max} and {@code increments} may be {@code NULL}
     * and are read via {@link ResultSet#getObject(String)}.</p>
     */
    public Map<String, List<CharTraitSkillBonus>> loadAllCharTraitSkillBonuses(Connection c) throws SQLException {
        final String sql = """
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
        return map;
    }
}
