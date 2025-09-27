package de.uniol.studycards.gui.screens.examselection;

import de.uniol.studycards.gui.screencomponents.moduleexam.ModuleExamVM;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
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
            Label empty = new Label("Keine Module verfügbar.");
            empty.getStyleClass().add("muted");
            boxModules.getChildren().add(empty);
            return;
        }

        for (ModuleExamVM vm : modules) {
            currentModules.add(vm);
            Node row = createModuleRow(vm);
            boxModules.getChildren().add(row);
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

    // UI: eine Modulzeile erzeugen (togglebar)
    private Node createModuleRow(ModuleExamVM vm) {
        HBox row = new HBox(12);
        row.setPadding(new Insets(8, 10, 8, 10));
        row.getStyleClass().add("module-row");

        Label lbl = new Label(vm.getModuleId() + " - " + vm.getName());
        HBox.setHgrow(lbl, Priority.ALWAYS);

        // Style-Bindung: selected → CSS-Klasse setzen/entfernen
        // (einfaches Pattern via Listener):
        vm.selectedProperty().addListener((obs, oldV, newV) -> {
            if (newV) {
                if (!row.getStyleClass().contains("selected")) row.getStyleClass().add("selected");
            } else {
                row.getStyleClass().remove("selected");
            }
        });
        // initial anwenden
        if (vm.isSelected() && !row.getStyleClass().contains("selected")) {
            row.getStyleClass().add("selected");
        }

        // Click/Tap toggelt Auswahl
        row.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                vm.setSelected(!vm.isSelected());
            }
        });

        row.getChildren().addAll(lbl);
        return row;
    }
}
