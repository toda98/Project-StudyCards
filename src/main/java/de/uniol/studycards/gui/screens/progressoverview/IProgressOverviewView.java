package de.uniol.studycards.gui.screens.progressoverview;

import java.util.List;

public interface IProgressOverviewView {
    void setPresenter(ProgressOverviewPresenter presenter);

    void showInfo(String message);
    void showError(String message);

    void renderSelectedModules(List<ProgressOverviewController.ModuleTile> tiles, String playerName);
    void renderChecklist(List<ProgressOverviewController.AreaLine> lines, ProgressOverviewPresenter.TotalLine total);
    void renderSemesterInfo(String text);
    void renderModuleDetails(ProgressOverviewPresenter.ModuleDetail detail);
}
