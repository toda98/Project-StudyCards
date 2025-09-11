package de.uniol.studycards.gui.cardgame;

import de.uniol.studycards.gamelogic.dto.HandViewModel;

public interface CardGameViewInterface {
    void showHand(HandViewModel vm);
    void showError(String message);
    void askForCardOrder();
    void showCardSelectionView();
}
