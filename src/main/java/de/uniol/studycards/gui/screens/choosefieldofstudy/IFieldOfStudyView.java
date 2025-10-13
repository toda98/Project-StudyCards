package de.uniol.studycards.gui.screens.choosefieldofstudy;

import de.uniol.studycards.gui.dto.FieldOfStudyDTO;

import java.util.List;

public interface IFieldOfStudyView {
    void setPresenter(FieldOfStudyPresenter presenter);

    void showInfo(String message);
    void showError(String message);

    void setItems(List<FieldOfStudyDTO.Item> items);
    String getSelectedId();
    void clearSelection();

}
