package de.uniol.studycards.gui.screens.skilloverview;

import java.util.List;

public interface ISkillOverviewView {
    void setPresenter(SkillOverviewPresenter presenter);

    void showInfo(String message);
    void showError(String message);

    void setSubjectItems(List<SkillOverviewController.SkillRow> rows);
    void setInterItems(List<SkillOverviewController.SkillRow> rows);
    void refreshTables();
}
