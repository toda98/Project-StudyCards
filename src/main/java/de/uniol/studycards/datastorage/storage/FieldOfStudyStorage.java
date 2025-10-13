package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;

import java.sql.*;
import java.util.*;

/**
 * Read-only storage for fields of study.
 */
public class FieldOfStudyStorage {

    /**
     * Loads all fields of study ordered by name.
     */
    public List<FieldOfStudy> loadFieldOfStudy(Connection c) throws SQLException {
        String sql = """
        SELECT field_of_study_id, name
        FROM field_of_study
        ORDER BY name
        """;

        List<FieldOfStudy> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new FieldOfStudy(
                        rs.getString("field_of_study_id"),
                        rs.getString("name")
                ));
            }
        }
        return list;
    }
}
