package de.uniol.studycards.gui.screens.choosefieldofstudy;

import de.uniol.studycards.gui.dto.FieldOfStudyDTO;

import java.util.List;

public interface IFieldOfStudyView {
    void setItems(List<FieldOfStudyDTO.Item> items);
    String getSelectedId();
    void clearSelection();

    void showInfo(String message);
    void showError(String message);

    void setPresenter(FieldOfStudyPresenter presenter);
}
