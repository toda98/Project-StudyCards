package de.uniol.studycards.gamelogic.domain.module;

public class FieldOfStudy {
    private final String fieldOfStudyId;
    private final String fieldOfStudyName;

    public FieldOfStudy(String fieldOfStudyId, String fieldOfStudyName) {
        this.fieldOfStudyId = fieldOfStudyId;
        this.fieldOfStudyName = fieldOfStudyName;
    }

    // Getter & Setter
    public String getFieldOfStudyId() {
        return fieldOfStudyId;
    }
    public String getFieldOfStudyName() {
        return fieldOfStudyName;
    }

    @Override
    public String toString() {
        return fieldOfStudyId + " – " + fieldOfStudyName;
    }
}
