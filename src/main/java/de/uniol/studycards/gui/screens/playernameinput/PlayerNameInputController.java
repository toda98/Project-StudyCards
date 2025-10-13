package de.uniol.studycards.gui.screens.playernameinput;

import javafx.application.Platform;
import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class PlayerNameInputController implements IPlayerNameInputView {
    private PlayerNameInputPresenter presenter;

    private Runnable onDeClick;
    private Runnable onEnClick;

    @FXML private Label lblTitle;
    @FXML private TextField txtPlayerName;
    @FXML private Button btnConfirm;
    @FXML private Button btnOptions;
    @FXML private Button btnBack;
    @FXML private Button btnHelp;
    @FXML private Button btnDe;
    @FXML private Button btnEn;

    @FXML
    private void initialize() {
        Platform.runLater(() -> {
            if (txtPlayerName != null) txtPlayerName.requestFocus();
        });
    }


    // ---------- Action: Buttons ----------
    @FXML private void onOptionClicked() {
        showInfo("Optionen sind noch nicht implementiert.");
    }
    @FXML private void onConfirmClicked() { if (presenter != null) presenter.onConfirmButton(); }
    @FXML private void onBackClicked()    { if (presenter != null) presenter.onBackButton(); }
    @FXML private void onHelpClicked()    { if (presenter != null) presenter.onHelpButton(); }

    @FXML private void onDeClicked() { if (onDeClick != null) onDeClick.run(); }
    @FXML private void onEnClicked() { if (onEnClick != null) onEnClick.run(); }


    // ---------- IPlayerNameInputView ----------
    @Override
    public void setPresenter(PlayerNameInputPresenter presenter) {
        this.presenter = presenter;
        Platform.runLater(() -> {
            if (this.presenter != null) this.presenter.onInit();
        });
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
    public String getNameInput() {
        return txtPlayerName != null ? txtPlayerName.getText() : null;
    }

    @Override
    public void clearInput() {
        if (txtPlayerName != null) txtPlayerName.clear();
    }

    @Override public void onClickDe(Runnable r) { this.onDeClick = r; }
    @Override public void onClickEn(Runnable r) { this.onEnClick = r; }
    @Override public void setDeButtonDisabled(boolean disabled) {
        btnDe.setDisable(disabled);
    }
    @Override public void setEnButtonDisabled(boolean disabled) {
        btnEn.setDisable(disabled);
    }


    // ---------- For Live Updates ----------
    @Override public StringProperty titleTextProperty() { return lblTitle.textProperty(); }
    @Override public StringProperty nameInputPromptTextProperty() {
        return txtPlayerName.promptTextProperty();
    }
    @Override public StringProperty confirmButtonTextProperty(){ return btnConfirm.textProperty(); }
    @Override public StringProperty optionsButtonTextProperty(){ return btnOptions.textProperty(); }
    @Override public StringProperty backButtonTextProperty() { return btnBack.textProperty(); }
    @Override public StringProperty helpButtonTextProperty() { return btnHelp.textProperty(); }
    @Override public StringProperty deButtonTextProperty() { return btnDe.textProperty(); }
    @Override public StringProperty enButtonTextProperty() { return btnEn.textProperty(); }


    // ---------- Private Methods ----------
    private static void showAlert(Alert.AlertType type, String header, String content) {
        Alert a = new Alert(type);
        a.setHeaderText(header);
        a.setContentText(content);
        a.showAndWait();
    }
}
