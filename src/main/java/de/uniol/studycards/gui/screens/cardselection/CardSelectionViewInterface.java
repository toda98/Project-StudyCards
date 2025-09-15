package de.uniol.studycards.gui.screens.cardselection;

import java.util.List;

// TODO [ALTE VERSION] An die neue Struktur anpassen
public interface CardSelectionViewInterface {
    void showUnplayedCards(List<String> cardNames);
    void showError(String message);
    void showCardGameView();
    void phaseEnded();
}
