package de.uniol.studycards.gui.dto.enums;

public enum RoundPhaseTypeDTO {
    LECTURE_PERIOD("Vorlesungszeit"),
    EXAMINATION_PERIOD("Prüfungsphase"),
    LECTURE_FREE_PERIOD("Vorlesungsfreie Zeit"),
    REPEAT_EXAMINATION("Wiederholungsprüfungen"),
    UNKNOWN("-");

    private final String displayName;

    RoundPhaseTypeDTO(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}