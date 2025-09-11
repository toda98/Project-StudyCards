package de.uniol.studycards.gui.cardselection;

import java.util.List;

public interface CardSelectionViewInterface {
    void showUnplayedCards(List<String> cardNames);
    void showError(String message);
    void showCardGameView();
    void phaseEnded();
}
