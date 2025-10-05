package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumArea;
import de.uniol.studycards.gamelogic.domain.curriculum.CurriculumModuleEntry;

import java.sql.*;
import java.util.*;

/**
 * Provides database access for curriculum structures of a field of study.
 *
 * <p>The {@code CurriculumStorage} loads curriculum-related metadata
 * such as required credits per area and the mapping of curriculum
 * types, areas, and modules. It is used to resolve dependencies
 * between study areas and their associated modules.</p>
 *
 */
public class CurriculumStorage {

    public List<CurriculumArea> loadAreasWithModules(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT
                ca.area_id                          AS area_id,
                ca.curriculum_type_id               AS ct_id,
                ca.field_of_study_id                AS fos_id,
                ca.name                             AS area_name,
                COALESCE(ca.required_credits, 0)    AS area_req,
                ca.min_required_credits             AS area_min,
                ca.max_required_credits             AS area_max,
                COALESCE(ca.sort_order, 0)          AS area_sort,
                camm.ROWID                          AS module_sort,
                m.module_id                         AS module_id,
                m.name                              AS module_name,
                m.credit_points                     AS module_cp
            FROM curriculum_area ca
            JOIN curriculum_type ct
                 ON ct.curriculum_type_id = ca.curriculum_type_id
            LEFT JOIN curriculum_area_module_map camm
                 ON camm.area_id = ca.area_id
            LEFT JOIN module m
                 ON m.module_id = camm.module_id
            WHERE ca.field_of_study_id = ?
            ORDER BY ca.sort_order, camm.ROWID
        """;

        Map<String, CurriculumArea> byId = new LinkedHashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String areaId = rs.getString("area_id");
                    CurriculumArea area =
                            byId.get(areaId);
                    if (area == null) {
                        area = new CurriculumArea(
                                areaId,
                                rs.getString("ct_id"),
                                rs.getString("fos_id"),
                                rs.getString("area_name"),
                                rs.getInt("area_req"),
                                (Integer) rs.getObject("area_min"),
                                (Integer) rs.getObject("area_max"),
                                rs.getInt("area_sort")
                        );
                        byId.put(areaId, area);
                    }

                    String moduleId = rs.getString("module_id");
                    if (moduleId != null) {
                        String moduleName = rs.getString("module_name");
                        Integer credits   = (Integer) rs.getObject("module_cp");
                        int moduleSort    = rs.getInt("module_sort"); // 0 wenn null
                        area.addModule(new CurriculumModuleEntry(
                                moduleId, moduleName, credits, moduleSort
                        ));
                    }
                }
            }
        }
        return new ArrayList<>(byId.values());
    }
}
