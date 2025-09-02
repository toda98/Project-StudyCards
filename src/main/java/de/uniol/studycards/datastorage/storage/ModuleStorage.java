package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.module.Module;

import java.sql.*;
import java.util.*;

/**
 * Provides database access for study modules and their requirements.
 *
 * <p>The {@code ModuleStorage} loads basic module data, prerequisites,
 * and minimum credit requirements from the database. It can combine
 * this information into {@link de.uniol.studycards.gamelogic.domain.module.Module}
 * objects that represent modules within a specific field of study.</p>
 *
 * <h2>Responsibilities:</h2>
 * <ul>
 *   <li>Loading basic module information (ID, name, credits).</li>
 *   <li>Loading prerequisites between modules (required modules).</li>
 *   <li>Loading minimum credit requirements before a module can be attempted.</li>
 *   <li>Assembling all of the above into complete module objects.</li>
 * </ul>
 *
 * <p>Helper class {@link BasicRow} is used for lightweight queries before
 * mapping results into domain objects.</p>
 */
public class ModuleStorage {

    /**
     * Loads basic module information for all modules in the database.
     *
     * @param c database connection
     * @return mapping of module IDs to basic information (name, credits)
     * @throws SQLException on database errors
     */
    public Map<String, BasicRow> loadBasicModules(Connection c) throws SQLException {
        String sql = """
            SELECT module_id, name, credit_points
            FROM module
        """;

        Map<String, BasicRow> map = new LinkedHashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("module_id"),
                        new BasicRow(rs.getString("module_id"),
                                rs.getString("name"),
                                rs.getInt("credit_points")));
            }
        }
        return map;
    }

    /**
     * Loads prerequisite modules for a given field of study.
     *
     * <p>Prerequisites are defined in {@code requirement_module_map} with type {@code MODULE_PASSED}.
     * Each entry specifies that a module requires another module to be passed before enrollment.</p>
     *
     * @param c       database connection
     * @param fieldId identifier of the field of study
     * @return mapping of module IDs to a list of required module IDs
     * @throws SQLException on database errors
     */
    public Map<String, List<String>> loadModulePrereqsForField(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT module_id, required_module_id
            FROM requirement_module_map
            WHERE field_of_study_id = ?
              AND requirement_type_id = 'MODULE_PASSED'
              AND required_module_id IS NOT NULL
        """;
        Map<String, List<String>> map = new HashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.computeIfAbsent(rs.getString("module_id"), k -> new ArrayList<>())
                            .add(rs.getString("required_module_id"));
                }
            }
        }
        return map;
    }

    /**
     * Loads minimum credit requirements for modules in a given field of study.
     *
     * <p>Requirements are defined in {@code requirement_module_map} with type {@code MIN_CREDITS}.
     * Each entry specifies that a player must have earned a minimum number of credits before
     * enrolling in the module.</p>
     *
     * @param c       database connection
     * @param fieldId identifier of the field of study
     * @return mapping of module IDs to their minimum required credits
     * @throws SQLException on database errors
     */
    public Map<String, Integer> loadMinCreditsReqsForField(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT module_id, min_credits_required
            FROM requirement_module_map
            WHERE field_of_study_id = ?
              AND requirement_type_id = 'MIN_CREDITS'
              AND min_credits_required IS NOT NULL
        """;

        Map<String, Integer> map = new HashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("module_id"), rs.getInt("min_credits_required"));
                }
            }
        }
        return map;
    }

    /**
     * Loads all modules for a given field of study, including their prerequisites
     * and minimum credit requirements.
     *
     * <p>This method combines results from {@link #loadBasicModules(Connection)},
     * {@link #loadModulePrereqsForField(Connection, String)}, and
     * {@link #loadMinCreditsReqsForField(Connection, String)}. It then filters
     * by modules assigned to the given field of study in {@code field_of_study_module_map}.</p>
     *
     * @param c       database connection
     * @param fieldId identifier of the field of study
     * @return list of fully constructed {@link de.uniol.studycards.gamelogic.domain.module.Module} objects
     * @throws SQLException on database errors
     */
    public List<Module> loadModulesForField(Connection c, String fieldId) throws SQLException {
        Map<String, BasicRow> base = loadBasicModules(c);
        Map<String, List<String>> prereq = loadModulePrereqsForField(c, fieldId);
        Map<String, Integer> minCred = loadMinCreditsReqsForField(c, fieldId);

        String sqlMap = """
            SELECT DISTINCT module_id
            FROM field_of_study_module_map
            WHERE field_of_study_id = ?
        """;

        Set<String> allowed = new LinkedHashSet<>();

        try (PreparedStatement ps = c.prepareStatement(sqlMap)) {
            ps.setString(1, fieldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) allowed.add(rs.getString("module_id"));
            }
        }

        List<Module> list = new ArrayList<>();
        for (String mid : allowed) {
            BasicRow br = base.get(mid);
            if (br == null) continue; // defensiv
            List<String> reqs = prereq.getOrDefault(mid, List.of());
            Integer mc = minCred.get(mid);
            list.add(new Module(br.id, br.name, br.credits, reqs, mc));
        }
        return list;
    }

    /**
     * Row representation of a module with only
     * ID, name, and credit points.
     */
    public static final class BasicRow {
        public final String id;
        public final String name;
        public final int credits;

        public BasicRow(String id, String name, int credits) {
            this.id = id; this.name = name; this.credits = credits;
        }
    }
}
