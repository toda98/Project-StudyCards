package de.uniol.studycards.gui.screens.cardselection;

import de.uniol.studycards.gui.common.fx.FxLoader;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardTileController;
import de.uniol.studycards.gui.screencomponents.playercard.PlayerCardVM;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;

import java.util.*;

public class CardSelectionController implements ICardSelectionView {
    @FXML private FlowPane flowKeep;
    @FXML private Button btnConfirmKeep;

    private CardSelectionPresenter presenter;
    private final Set<Integer> selectedIndices = new HashSet<>(); // Indizes relativ zur Unplayed-Liste
    private int total = 0;

    @FXML
    private void initialize() {}

    // ---------- ICardSelectionView ----------
    @Override
    public void setPresenter(CardSelectionPresenter presenter) {
        this.presenter = presenter;
        presenter.onInit();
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
        if (presenter != null) {
            List<Integer> ordered = new ArrayList<>(selectedIndices);
            presenter.onConfirmKeep(ordered);
        }
    }

    // ICardSelectionView-Methoden
    @Override
    public void showKeepableCards(List<PlayerCardVM> vms) {
        flowKeep.getChildren().clear();
        selectedIndices.clear();
        total = (vms == null) ? 0 : vms.size();
        if (total == 0) {
            updateButtonText();
            return;
        }
        for (int i = 0; i < vms.size(); i++) {
            int idx = i;
            PlayerCardVM vm = vms.get(i);
            Node tile = FxLoader.load("/tiles/PlayerCardTile.fxml", l -> {
                PlayerCardTileController ctrl = l.getController();
                ctrl.setViewModel(vm);
            });
            tile.getStyleClass().add("keep-card");
            tile.setOnMouseClicked(e -> toggleSelect(tile, idx));
            flowKeep.getChildren().add(tile);
        }
        updateButtonText();
    }

    @Override
    public void setConfirmCounter(int selected, int max) {
        btnConfirmKeep.setText("Auswahl bestätigen " + selected + " / " + max);
    }


    // ---------- Private Helper ----------
    private void toggleSelect(Node tile, int idx) {
        if (selectedIndices.contains(idx)) {
            selectedIndices.remove(idx);
            tile.setStyle("-fx-border-color: black; -fx-border-width: 2;"); // Auswahl entfernen
        } else {
            selectedIndices.add(idx);
            tile.setStyle("-fx-border-color: cornflowerblue; -fx-border-width: 2;");
        }
        updateButtonText();
    }

    private void updateButtonText() {
        int sel = selectedIndices.size();
        btnConfirmKeep.setText("Auswahl bestätigen " + sel + " / " + total);
    }
}
