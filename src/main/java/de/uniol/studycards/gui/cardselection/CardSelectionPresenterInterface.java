package de.uniol.studycards.gui.cardselection;

import java.util.List;

public interface CardSelectionPresenterInterface {
    void showUnplayedCards(List<String> cardNames);
    void showError(String message);
    void showCardGameView();
    void phaseEnded();
}
