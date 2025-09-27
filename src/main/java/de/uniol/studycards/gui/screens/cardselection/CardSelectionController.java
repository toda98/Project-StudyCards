package de.uniol.studycards.gui.screens.cardselection;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;

public class CardSelectionController implements ICardSelectionView {
    @FXML private FlowPane flowKeep;
    @FXML private Button btnConfirmKeep;

    private CardSelectionPresenter presenter;

    @FXML
    private void initialize() {
        presenter = new CardSelectionPresenter(this);
        // später: presenter.loadInitial();
    }

    @FXML
    private void onOptionsClicked() {
        // TODO: Optionen öffnen
    }

    @FXML
    private void onHelpClicked() {
        // TODO: Hilfe anzeigen
    }

    @FXML
    private void onConfirmKeepClicked() {
        // TODO: Auswahl an Presenter melden
    }

    // ICardSelectionView-Methoden (später befüllen)
    @Override
    public void showKeepableCards(java.util.List<?> vms) {
        // TODO: Tiles erzeugen & in flowKeep hinzufügen
    }

    @Override
    public void setConfirmCounter(int selected, int max) {
        btnConfirmKeep.setText("Auswahl bestätigen " + selected + " / " + max);
    }
}
