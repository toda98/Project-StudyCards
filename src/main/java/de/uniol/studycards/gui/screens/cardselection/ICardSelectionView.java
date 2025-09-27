package de.uniol.studycards.gui.screens.cardselection;

import java.util.List;

public interface ICardSelectionView {
    void showKeepableCards(List<?> vms);
    void setConfirmCounter(int selected, int max);
}