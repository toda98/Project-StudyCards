package de.uniol.studycards.gui.screens.studymoduleoverview;

import java.util.List;

public interface IStudyModuleOverviewView {
    void setPresenter(StudyModuleOverviewPresenter presenter);

    void showInfo(String message);
    void showError(String message);

    void renderAreas(List<StudyModuleOverviewController.AreaBlock> blocks);
}
