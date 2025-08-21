package de.uniol.studycards.gamelogic.domain.skill;

public enum SkillType {
    SUBJECT_SPECIFIC,
    INTERDISCIPLINARY;

    public static SkillType fromDb(String dbVal) {
        if (dbVal == null) {
            throw new IllegalArgumentException("skill_type_id is NULL");
        }
        String norm = dbVal.trim().toUpperCase();
        try {
            return SkillType.valueOf(norm);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown skill_type_id: '" + dbVal + "'", ex);
        }
    }
}
