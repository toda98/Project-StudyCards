package de.uniol.studycards.gui.screens.cardgame;


public interface ICardGameView {


    // ---------- Standard ----------
    void setPresenter(CardGamePresenter presenter);
    void showInfo(String message);
    void showError(String message);
}
