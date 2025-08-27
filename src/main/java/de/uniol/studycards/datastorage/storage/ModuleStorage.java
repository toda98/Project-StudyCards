package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.module.Module;

import java.sql.*;
import java.util.*;

public class ModuleStorage {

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

    public static final class BasicRow {
        public final String id;
        public final String name;
        public final int credits;

        public BasicRow(String id, String name, int credits) {
            this.id = id; this.name = name; this.credits = credits;
        }
    }
}
