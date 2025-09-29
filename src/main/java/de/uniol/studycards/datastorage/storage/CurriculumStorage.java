package de.uniol.studycards.datastorage.storage;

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
 * <h2>Data structures:</h2>
 * <ul>
 *   <li>{@link AreaRequirementRow} – represents credit requirements for a curriculum area
 *       (including optional minimum and maximum values).</li>
 *   <li>{@link TypeAreaModuleRow} – represents a denormalized row combining
 *       curriculum type, area, and module information for ordered output.</li>
 * </ul>
 */
public class CurriculumStorage {

    /**
     * Represents the required credits for a specific curriculum area.
     * Includes optional minimum and maximum limits.
     */
    public static final class AreaRequirementRow {
        public final String curriculumTypeId;
        public final String areaId;
        public final String areaName;
        public final int requiredCredits;
        public final Integer minRequired;
        public final Integer maxRequired;
        public Integer minRequiredCredits;

        public AreaRequirementRow(String ct, String aid, String aname, int req, Integer min, Integer max) {
            this.curriculumTypeId = ct;
            this.areaId = aid;
            this.areaName = aname;
            this.requiredCredits = req;
            this.minRequired = min;
            this.maxRequired = max;
        }
    }

    /**
     * Represents a row combining curriculum type, area, and module information.
     * <p>Used to retrieve and display the full hierarchy in ordered form.</p>
     */
    public static final class TypeAreaModuleRow {
        public final String curriculumTypeId;
        public final String curriculumTypeName;

        public final String areaId;
        public final String areaName;
        public final int areaRequiredCredits;

        public final String moduleId;
        public final String moduleName;
        public final Integer moduleCredits;
        public final Integer areaMinRequired;
        public final Integer areaMaxRequired;

        public TypeAreaModuleRow(
                String ctId, String ctName,
                String areaId, String areaName, int areaReq,
                Integer areaMin, Integer areaMax,
                String mId, String mName, Integer mCredits
        ) {
            this.curriculumTypeId = ctId;
            this.curriculumTypeName = ctName;
            this.areaId = areaId;
            this.areaName = areaName;
            this.areaRequiredCredits = areaReq;
            this.areaMinRequired = areaMin;
            this.areaMaxRequired = areaMax;
            this.moduleId = mId;
            this.moduleName = mName;
            this.moduleCredits = mCredits;
        }
    }

    /**
     * Loads required credit points per curriculum area for a given field of study.
     *
     * @param c       database connection
     * @param fieldId identifier of the field of study
     * @return list of credit requirements grouped by curriculum area
     * @throws SQLException on database errors
     */
    public List<AreaRequirementRow> loadCreditRequirementsByArea(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT area_id, curriculum_type_id, name, required_credits, min_required_credits, max_required_credits
            FROM curriculum_area
            WHERE field_of_study_id = ?
            ORDER BY sort_order, ROWID
        """;

        List<AreaRequirementRow> list = new ArrayList<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AreaRequirementRow(
                            rs.getString("curriculum_type_id"),
                            rs.getString("area_id"),
                            rs.getString("name"),
                            rs.getInt("required_credits"),
                            (Integer) rs.getObject("min_required_credits"),
                            (Integer) rs.getObject("max_required_credits")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Loads all curriculum types, areas, and associated modules for a field of study.
     * The results are ordered by the internal database row order.
     *
     * @param c       database connection
     * @param fieldId identifier of the field of study
     * @return ordered list of type–area–module mappings
     * @throws SQLException on database errors
     */
    public List<TypeAreaModuleRow> loadTypeAreaModulesOrdered(Connection c, String fieldId) throws SQLException {
        String sql = """
            SELECT
                ca.curriculum_type_id                       AS ct_id,
                ct.name                                     AS ct_name,
                ca.area_id                                  AS area_id,
                ca.name                                     AS area_name,
                COALESCE(ca.required_credits, 0)            AS area_req,
                ca.min_required_credits                     AS area_min,
                ca.max_required_credits                     AS area_max,
                m.module_id                                 AS module_id,
                m.name                                      AS module_name,
                m.credit_points                             AS module_cp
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

        List<TypeAreaModuleRow> rows = new ArrayList<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fieldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new TypeAreaModuleRow(
                            rs.getString("ct_id"),
                            rs.getString("ct_name"),
                            rs.getString("area_id"),
                            rs.getString("area_name"),
                            rs.getInt("area_req"),
                            (Integer) rs.getObject("area_min"),
                            (Integer) rs.getObject("area_max"),
                            rs.getString("module_id"),
                            rs.getString("module_name"),
                            (Integer) rs.getObject("module_cp")
                    ));
                }
            }
        }
        return rows;
    }
}
