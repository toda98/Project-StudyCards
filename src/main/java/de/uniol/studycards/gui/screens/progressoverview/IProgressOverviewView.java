package de.uniol.studycards.gui.screens.progressoverview;

import java.util.List;

public interface IProgressOverviewView {
    // oben links
    void renderSelectedModules(List<ProgressOverviewController.ModuleTile> tiles, String playerName);

    // mitte oben (Checkliste)
    void renderChecklist(List<ProgressOverviewController.AreaLine> lines, ProgressOverviewPresenter.TotalLine total);

    // rechts oben (Semester)
    void renderSemesterInfo(String text);

    // unten links (Moduldetails)
    void renderModuleDetails(ProgressOverviewPresenter.ModuleDetail detail);

    // standard
    void showInfo(String message);
    void showError(String message);
    void setPresenter(ProgressOverviewPresenter presenter);
}
