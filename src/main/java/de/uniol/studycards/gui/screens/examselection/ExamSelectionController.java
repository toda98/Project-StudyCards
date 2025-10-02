package de.uniol.studycards.gui.screens.examselection;

import de.uniol.studycards.gui.common.fx.FxLoader;
import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamTileController;
import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamVM;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

public class ExamSelectionController implements IExamSelectionView {

    private ExamSelectionPresenter presenter;

    @FXML private Label lblTitle;
    @FXML private Label lblHint;
    @FXML private VBox  boxModules;   // Container für dynamische Modulzeilen
    @FXML private Button btnSkip;
    @FXML private Button btnConfirm;

    // lokale Liste (gebunden an UI)
    private final List<ModuleExamVM> currentModules = new ArrayList<>();

    @FXML
    private void initialize() {
        // Presenter wird vom SceneManager gesetzt, onInit dort aufrufen
    }

    // IView
    @Override
    public void setPresenter(ExamSelectionPresenter presenter) {
        this.presenter = presenter;
    }

    @Override
    public void setTitle(String titleText) {
        lblTitle.setText(titleText != null ? titleText : "");
    }

    @Override
    public void setHintText(String hint) {
        lblHint.setText(hint != null ? hint : "");
    }

    @Override
    public void showModules(List<ModuleExamVM> modules) {
        currentModules.clear();
        boxModules.getChildren().clear();

        if (modules == null || modules.isEmpty()) {
            boxModules.getChildren().add(emptyPlaceholder("Keine Module verfügbar."));
            return;
        }

        currentModules.addAll(modules);
        for (ModuleExamVM vm : modules) {
            Node tile = createModuleExamTile(vm);
            boxModules.getChildren().add(tile);
        }
    }

    @Override
    public List<ModuleExamVM> getCurrentModules() {
        return new ArrayList<>(currentModules);
    }

    @Override
    public void showInfo(String msg) { System.out.println("[INFO] " + msg); }

    @Override
    public void showError(String msg) { System.err.println("[ERROR] " + msg); }

    // Buttons
    @FXML
    private void onSkipClicked() {
        if (presenter != null) presenter.onSkipClicked();
    }

    @FXML
    private void onConfirmClicked() {
        if (presenter != null) presenter.onConfirmClicked();
    }

    @FXML
    private void onOptionsClicked() {
        if (presenter != null) presenter.onOptionsClicked();
    }

    @FXML
    private void onHelpClicked() {
        if (presenter != null) presenter.onHelpClicked();
    }


    // ---------- Private Helper ----------
    private Node emptyPlaceholder(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: gray;");
        return l;
    }


    // ---------- Helpers für Tiles ----------
    private Node createModuleExamTile(ModuleExamVM vm) {
        return FxLoader.load("/tiles/ModuleExamTile.fxml", l -> {
            ModuleExamTileController ctrl = l.getController();
            ctrl.setViewModel(vm);
        });
    }
}
