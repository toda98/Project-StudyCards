package de.uniol.studycards.gui.screens.playernameinput;

import javafx.beans.property.StringProperty;

public interface IPlayerNameInputView {
    void setPresenter(PlayerNameInputPresenter presenter);

    void showInfo(String message);
    void showError(String message);

    String getNameInput();
    void clearInput();

    StringProperty titleTextProperty();
    StringProperty nameInputPromptTextProperty();
    StringProperty confirmButtonTextProperty();
    StringProperty optionsButtonTextProperty();
    StringProperty backButtonTextProperty();
    StringProperty helpButtonTextProperty();
    StringProperty deButtonTextProperty();
    StringProperty enButtonTextProperty();

    void onClickDe(Runnable r);
    void onClickEn(Runnable r);
    void setDeButtonDisabled(boolean disabled);
    void setEnButtonDisabled(boolean disabled);
}
