package de.uniol.studycards.gui.screens.examselection;

import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamVM;
import java.util.List;

public interface IExamSelectionView {
    void setPresenter(ExamSelectionPresenter presenter);

    void setTitle(String titleText);
    void setHintText(String hint);

    void showModules(List<ModuleExamVM> modules);
    List<ModuleExamVM> getCurrentModules();

    void showInfo(String msg);
    void showError(String msg);
}
