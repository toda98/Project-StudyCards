package de.uniol.studycards.gui.scene;

public enum SceneId {
    PLAYER_NAME_INPUT("PlayerNameInputView.css"),
    CHOOSE_FIELD_OF_STUDY("FieldOfStudyView.css"),
    CHARACTER_RATING("CharacterRatingView.css"),
    SKILL_OVERVIEW("SkillOverviewView.css"),
    STUDY_MODULE_OVERVIEW("StudyModuleOverviewView.css"),
    PROGRESS_OVERVIEW("ProgressOverviewView.css"),
    CARD_GAME("CardGameView.css"),
    CARD_SELECTION("CardSelectionView.css"),
    EXAM_SELECTION("ExamSelectionView.css");

    private final String cssFile;

    SceneId(String cssFile) {
        this.cssFile = cssFile;
    }


    // ---------- Getter & Setter ----------
    public String getCssFile() {
        return cssFile;
    }
}
