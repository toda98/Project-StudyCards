package de.uniol.studycards.gui.screens.studymoduleoverview;

import java.util.List;

public interface IStudyModuleOverviewView {
    void renderAreas(List<StudyModuleOverviewController.AreaBlock> blocks);
    void showInfo(String message);
    void showError(String message);
    void setPresenter(StudyModuleOverviewPresenter presenter);
}
