package de.uniol.studycards.gui.screens.playernameinput;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;

public class PlayerNameInputController implements IPlayerNameInputView {

    @FXML private TextField txtPlayerName;

    private PlayerNameInputPresenter presenter;

    @FXML
    private void initialize() {
        Platform.runLater(() -> {
            if (txtPlayerName != null) {
                txtPlayerName.requestFocus();
            }
        });
    }


    /* -------- FXML Action -------- */
    @FXML private void onOptionClicked() {
        showInfo("Optionen sind noch nicht implementiert.");
    }
    @FXML private void onConfirmClicked() {
        presenter.onConfirmButton();
    }
    @FXML private void onBackClicked() {
        presenter.onBackButton();
    }
    @FXML private void onHelpClicked() {
        presenter.onHelpButton();
    }


    /* -------- View-Interface -------- */
    @Override
    public String getNameInput() {
        return txtPlayerName != null ? txtPlayerName.getText() : null;
    }

    @Override
    public void clearInput() {
        if (txtPlayerName != null) txtPlayerName.clear();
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
    public void setPresenter(PlayerNameInputPresenter presenter) {
        this.presenter = presenter;
    }


    /* -------- Helper -------- */
    private static void showAlert(Alert.AlertType type, String header, String content) {
        Alert a = new Alert(type);
        a.setHeaderText(header);
        a.setContentText(content);
        a.showAndWait();
    }
}
