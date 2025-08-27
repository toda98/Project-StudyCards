package de.uniol.studycards.datastorage.storage;

import java.sql.*;
import java.util.*;

public class ModuleAssignmentStorage {

    public Map<String, Map<String, Integer>> loadSkillRewardsPerModule(Connection c) throws SQLException {
        String sql = """
            SELECT module_id, skill_id, max_reward_value
            FROM skill_module_map
        """;

        Map<String, Map<String, Integer>> byModule = new HashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String moduleId = rs.getString("module_id");
                String skillId  = rs.getString("skill_id");
                int maxVal      = rs.getInt("max_reward_value");
                byModule.computeIfAbsent(moduleId, k -> new HashMap<>()).put(skillId, maxVal);
            }
        }
        return byModule;
    }
}
