package de.uniol.studycards.datastorage.storage;

import java.sql.*;
import java.util.*;

/**
 * Provides database access for module-to-skill assignments.
 *
 * <p>The {@code ModuleSkillRewardStorage} loads skill rewards associated
 * with modules from the {@code skill_module_map} table. Each mapping defines
 * which skills can be rewarded by a module and the maximum achievable value.</p>
 *
 * <p>Results are grouped by module ID and then by skill ID for efficient lookup.</p>
 */
public class ModuleSkillRewardStorage {

    /**
     * Loads all skill rewards per module.
     *
     * <p>The result is a nested map structure:
     * <ul>
     *   <li>First key: {@code module_id}</li>
     *   <li>Second key: {@code skill_id}</li>
     *   <li>Value: maximum reward value for the skill</li>
     * </ul>
     * </p>
     *
     * @param c database connection
     * @return nested map of modules to their skill reward values
     * @throws SQLException on database errors
     */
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
