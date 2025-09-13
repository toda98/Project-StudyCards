package de.uniol.studycards.gui.screens.skilloverview;

import java.util.List;

public interface ISkillOverviewView {
    void setSubjectItems(List<SkillOverviewController.SkillRow> rows);
    void setInterItems(List<SkillOverviewController.SkillRow> rows);
    void refreshTables();

    void showInfo(String message);
    void showError(String message);

    void setPresenter(SkillOverviewPresenter presenter);
}
