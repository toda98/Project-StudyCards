package de.uniol.studycards.gui.screens.playernameinput;

public interface IPlayerNameInputView {
    String getNameInput();
    void clearInput();
    void showInfo(String message);
    void showError(String message);
    void setPresenter(PlayerNameInputPresenter presenter);
}
