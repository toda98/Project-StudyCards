package de.uniol.studycards.gamelogic.domain.module;

/**
 * Immutable metadata for a field of study (id and display name).
 */
public class FieldOfStudy {
    private final String fieldOfStudyId;
    private final String fieldOfStudyName;

    public FieldOfStudy(String fieldOfStudyId, String fieldOfStudyName) {
        this.fieldOfStudyId = fieldOfStudyId;
        this.fieldOfStudyName = fieldOfStudyName;
    }


    // ---------- Getter & Setter ----------
    public String getFieldOfStudyId() {
        return fieldOfStudyId;
    }
    public String getFieldOfStudyName() {
        return fieldOfStudyName;
    }

    /** Returns a compact label in the form {@code "<id> – <name>"} (en dash). */
    @Override
    public String toString() {
        return fieldOfStudyId + " – " + fieldOfStudyName;
    }
}
