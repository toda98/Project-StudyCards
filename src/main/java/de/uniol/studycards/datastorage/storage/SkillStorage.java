package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.skill.Skill;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;

import java.sql.*;
import java.util.*;

/**
 * Read-only storage for skills and their types.
 * Uses the provided {@link Connection} as-is; the caller is responsible for transaction handling.
 */
public class SkillStorage {

    /**
     * Loads all skills joined with their {@code skill_type}, ordered by type and name.
     * <p>
     * Notes:
     * <ul>
     *   <li>{@code max_value} defaults to {@code 10} via {@code COALESCE}.</li>
     *   <li>The in-memory {@code currentValue} is initialized to {@code 0}.</li>
     *   <li>{@link SkillType#fromDb(String)} is used to map {@code skill_type_id} to the enum.</li>
     * </ul>
     * </p>
     *
     * @param c open JDBC connection (not closed here)
     * @return list of {@link Skill} instances
     * @throws SQLException if the query fails
     */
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

    /**
     * Loads only subject-specific skills mapped to the given field of study.
     *
     * @param c       open JDBC connection (not closed here)
     * @param fieldId field_of_study_id to filter by
     * @return list of subject-specific skills for the field
     * @throws SQLException on database errors
     */
    public List<Skill> loadSubjectSpecificSkillsForFieldOfStudy(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT DISTINCT s.skill_id, s.name, COALESCE(s.max_value,10) AS max_value, st.skill_type_id
            FROM skill s
            JOIN skill_type st ON st.skill_type_id = s.skill_type_id
            JOIN field_of_study_skill_map m ON m.skill_id = s.skill_id
            WHERE m.field_of_study_id = ? AND st.skill_type_id = ?
            ORDER BY s.name
        """;
        List<Skill> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            ps.setString(2, SkillType.SUBJECT_SPECIFIC.name());
            try (ResultSet rs = ps.executeQuery()) {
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
        }
        return list;
    }

    /**
     * Loads interdisciplinary skills plus subject-specific skills mapped to the field of study.
     *
     * @param c       open JDBC connection (not closed here)
     * @param fieldId field_of_study_id used to resolve subject-specific mappings
     * @return combined list (interdisciplinary + subject-specific)
     * @throws SQLException on database errors
     */
    public List<Skill> loadSkillsForFieldOfStudyIncludingInterdisciplinary(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT DISTINCT s.skill_id, s.name, COALESCE(s.max_value,10) AS max_value, st.skill_type_id
            FROM skill s
            JOIN skill_type st ON st.skill_type_id = s.skill_type_id
            LEFT JOIN field_of_study_skill_map m
              ON m.skill_id = s.skill_id AND m.field_of_study_id = ?
            WHERE st.skill_type_id = ? OR m.field_of_study_id IS NOT NULL
            ORDER BY st.skill_type_id, s.name
        """;
        List<Skill> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            ps.setString(2, SkillType.INTERDISCIPLINARY.name());
            try (ResultSet rs = ps.executeQuery()) {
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
        }
        return list;
    }
}
