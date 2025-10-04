package de.uniol.studycards.gui.screens.cardselection;

import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;

import java.util.List;

public interface ICardSelectionView {
    // ---------- Wire-up ----------
    void setPresenter(CardSelectionPresenter presenter);

    void showKeepableCards(List<PlayerCardVM> vms);
    void setConfirmCounter(int selected, int max);
}