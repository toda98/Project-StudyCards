package de.uniol.studycards.gui.screens.choosefieldofstudy;

import de.uniol.studycards.gui.dto.FieldOfStudyDTO;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;

import java.util.List;

public class FieldOfStudyController implements IFieldOfStudyView {
    private FieldOfStudyPresenter presenter;

    @FXML private ListView<FieldOfStudyDTO.Item> listFos;

    @FXML
    private void initialize() {
        listFos.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(FieldOfStudyDTO.Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle(null);
                } else {
                    setText(item.label);
                }
            }
        });

        // ---------- Single Selection ----------
        listFos.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // ---------- Bei Doppelklick direkt bestätigen ----------
        listFos.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getClickCount() == 2 && presenter != null) {
                presenter.onConfirmButton();
            }
        });

        Platform.runLater(() -> listFos.requestFocus());
    }


    // ---------- Action: Buttons ----------
    @FXML private void onOptionClicked() { showInfo("Optionen sind noch nicht implementiert."); }
    @FXML private void onConfirmClicked() { if (presenter != null) presenter.onConfirmButton(); }
    @FXML private void onBackClicked() { if (presenter != null) presenter.onBackButton(); }
    @FXML private void onHelpClicked() { if (presenter != null) presenter.onHelpButton(); }


    // ---------- IFieldOfStudyView ----------
    @Override
    public void setPresenter(FieldOfStudyPresenter presenter) {
        this.presenter = presenter;
    }

    @Override
    public void showInfo(String message) {
        showAlert(Alert.AlertType.INFORMATION, null, message);
    }

    @Override
    public void showError(String message) {
        showAlert(Alert.AlertType.ERROR, "Eingabe ungültig", message);
    }

    @Override
    public void setItems(List<FieldOfStudyDTO.Item> items) {
        listFos.getItems().setAll(items);
    }

    @Override
    public String getSelectedId() {
        FieldOfStudyDTO.Item sel = listFos.getSelectionModel().getSelectedItem();
        return sel == null ? null : sel.id;
    }

    @Override
    public void clearSelection() {
        listFos.getSelectionModel().clearSelection();
    }


    // ---------- Private Methods ----------
    private static void showAlert(Alert.AlertType type, String header, String content) {
        Alert a = new Alert(type);
        a.setHeaderText(header);
        a.setContentText(content);
        a.showAndWait();
    }
}
