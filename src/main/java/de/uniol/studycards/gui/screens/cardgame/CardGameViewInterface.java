package de.uniol.studycards.gui.screens.cardgame;

import de.uniol.studycards.gui.dto.HandViewModel;

public interface CardGameViewInterface {
    void showHand(HandViewModel vm);
    void showError(String message);
    void askForCardOrder();
    void showCardSelectionView();
}
