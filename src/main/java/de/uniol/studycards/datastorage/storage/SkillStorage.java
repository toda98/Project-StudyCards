package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;

import java.sql.*;
import java.util.*;

public class SkillStorage {
    public List<Skill> loadAllSkills(Connection c) throws SQLException {
        String sql = """
            SELECT s.skill_id, s.name, COALESCE(s.max_value,10) AS max_value, st.skill_type_id
            FROM skill s
            JOIN skill_type st ON st.skill_type_id = s.skill_type_id
            ORDER BY st.skill_type_id, s.name
        """;

        List<Skill> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Skill(
                        rs.getString("skill_id"),
                        rs.getString("name"),
                        rs.getInt("max_value"),
                        0,
                        SkillType.fromDb(rs.getString("skill_type_id"))
                ));
            }
        }
        return list;
    }
}
