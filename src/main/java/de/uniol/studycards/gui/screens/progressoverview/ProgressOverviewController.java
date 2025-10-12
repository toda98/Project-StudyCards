package de.uniol.studycards.gui.screens.progressoverview;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ProgressOverviewController implements IProgressOverviewView {

    /* FXML */
    @FXML private Label lblSelectedHeader;
    @FXML private FlowPane flowSelectedModules;
    @FXML private ScrollPane spSelectedModules;

    @FXML private TableView<ChecklistRow> tblChecklist;
    @FXML private TableColumn<ChecklistRow, String> colAreaName;
    @FXML private TableColumn<ChecklistRow, String> colAreaPoints;

    @FXML private Label lblSemesterInfo;
    @FXML private HBox flowActiveEvents;

    @FXML private Label lblModuleTitle;
    @FXML private Label lblModuleMandatory;
    @FXML private Label lblModuleDescription;
    @FXML private ScrollPane spModuleDesc;
    @FXML private Label lblExamType;
    @FXML private ListView<String> listSkillRewards;
    @FXML private Label lblAttempts;
    @FXML private Label lblFreeAttempt;
    @FXML private Region regionModuleCard;

    private ProgressOverviewPresenter presenter;

    private final Set<String> selectedModuleIds = new LinkedHashSet<>();

    @FXML
    private void initialize() {
        // Tabelle "Curriculum – Checkliste" konfigurieren
        if (tblChecklist != null) {
            tblChecklist.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
            colAreaName.setCellValueFactory(data -> data.getValue().nameProperty());
            colAreaPoints.setCellValueFactory(data -> data.getValue().pointsProperty());
            colAreaName.setStyle("-fx-padding: 0 0 0 12;");
            colAreaPoints.setStyle("-fx-alignment: CENTER");

            // Total-Zeile fett darstellen
            tblChecklist.setRowFactory(tv -> new TableRow<>() {
                @Override protected void updateItem(ChecklistRow row, boolean empty) {
                    super.updateItem(row, empty);
                    if (empty || row == null) {
                        setStyle("");
                    } else {
                        setStyle(row.isTotal() ? "-fx-font-weight: bold;" : "");
                    }
                }
            });
        }

        if (spModuleDesc != null) {
            spModuleDesc.skinProperty().addListener((obs, oldSkin, newSkin) -> {
                Region vp = (Region) spModuleDesc.lookup(".viewport");
                if (vp != null) {
                    vp.setStyle("-fx-background-color: transparent;");
                }
            });
            Region vp = (Region) spModuleDesc.lookup(".viewport");
            if (vp != null) {
                vp.setStyle("-fx-background-color: transparent;");
            }
        }
    }

    /* ---------- Buttons ---------- */
    @FXML private void onOptionClicked()        { showInfo("Optionen sind noch nicht implementiert."); }
    @FXML private void onBackClicked()          { if (presenter != null) presenter.onBack(); }
    @FXML private void onGlossaryClicked()      { if (presenter != null) presenter.onGlossary(); }
    @FXML private void onHelpClicked()          { if (presenter != null) presenter.onHelp(); }
    @FXML private void onSkillsClicked()        { if (presenter != null) presenter.onSkills(); }
    @FXML private void onStartSemesterClicked() { if (presenter != null) presenter.onStartSemester(); }

    @Override
    public void setPresenter(ProgressOverviewPresenter presenter) {
        this.presenter = presenter;
    }

    /* ---------- Render: Ausgewählte Module ---------- */
    @Override
    public void renderSelectedModules(List<ModuleTile> tiles, String playerName) {
        lblSelectedHeader.setText("Ausgewählte Modulliste von " + (playerName == null ? "—" : playerName));
        flowSelectedModules.getChildren().clear();

        for (ModuleTile t : tiles) {
            Button btn = new Button();
            btn.setPrefWidth(180);
            btn.setPrefHeight(50);
            btn.setWrapText(true);
            btn.setFocusTraversable(false);

            String text = t.moduleId + " | " + t.attempts + " / " + t.maxAttemptsText + " | " + t.credits + " KP";
            btn.setText(text);
            btn.setStyle("-fx-alignment: CENTER_LEFT; -fx-padding: 8 12;");

            String baseStyle = "-fx-background-radius: 8; -fx-border-radius: 8;";
            if (t.selected) {
                btn.setStyle(baseStyle + " -fx-background-color: #3498db; -fx-text-fill: white;");
            } else {
                btn.setStyle(baseStyle + " -fx-background-color: white;");
            }

            btn.setOnAction(ev -> {
                boolean wasSelected = selectedModuleIds.contains(t.moduleId);
                selectedModuleIds.clear(); // genau 1 aktiv anzeigen
                if (!wasSelected) {
                    selectedModuleIds.add(t.moduleId);
                    t.selected = true;
                } else {
                    t.selected = false;
                }
                if (presenter != null) presenter.onModuleSelectionChanged(t.moduleId, t.selected);
            });

            flowSelectedModules.getChildren().add(btn);
        }
    }

    /* ---------- Render: Checkliste (als TableView) ---------- */
    @Override
    public void renderChecklist(List<AreaLine> lines, ProgressOverviewPresenter.TotalLine total) {
        if (tblChecklist == null) return;

        ObservableList<ChecklistRow> items = FXCollections.observableArrayList();
        for (AreaLine l : lines) {
            items.add(new ChecklistRow(l.areaId(), l.areaName(), l.earned(), l.requiredDisplay(), false));
        }
        if (total != null) {
            items.add(new ChecklistRow(
                    "__TOTAL__", "Gesamte KP",
                    total.earned(),
                    Integer.toString(total.required()),
                    true
            ));
        }
        tblChecklist.setItems(items);
        tblChecklist.refresh();
    }

    /* ---------- Render: Semester ---------- */
    @Override
    public void renderSemesterInfo(String text) {
        lblSemesterInfo.setText(text);
    }

    /* ---------- Render: Moduldetails ---------- */
    @Override
    public void renderModuleDetails(ProgressOverviewPresenter.ModuleDetail d) {
        if (d == null) {
            lblModuleTitle.setText("– Modul auswählen –");
            lblModuleMandatory.setText("Pflichtmodul: – (Platzhalter)");
            lblModuleDescription.setText("Noch keine Beschreibung (Platzhalter).");
            lblExamType.setText("– (Platzhalter)");
            listSkillRewards.getItems().setAll(new ArrayList<>());
            lblAttempts.setText("Klausurversuche: 0 / 3");
            lblFreeAttempt.setText("Freiversuch: 0 / 1 (Platzhalter)");
            return;
        }

        lblModuleTitle.setText(d.title());
        lblModuleMandatory.setText("Pflichtmodul: " + (d.isMandatory() ? "Ja" : "Nein") + " (Platzhalter)");
        lblModuleDescription.setText(d.description() != null ? d.description() : "–");
        lblExamType.setText(d.examType() != null ? d.examType() : "– (Platzhalter)");
        listSkillRewards.getItems().setAll(d.skillRewards());
        lblAttempts.setText("Klausurversuche: " + d.attempts() + " / " + d.maxAttempts());
        lblFreeAttempt.setText("Freiversuch: 0 / 1 (Platzhalter)");
    }

    /* ---------- Standard ---------- */
    @Override
    public void showInfo(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null); a.showAndWait();
    }

    @Override
    public void showError(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        a.setHeaderText("Hinweis"); a.showAndWait();
    }

    /* ---------- VM-Typen ---------- */
    public record AreaLine(String areaId, String areaName, int earned, String requiredDisplay) {}

    public static final class ModuleTile {
        public final String moduleId;
        public final String name;
        public final int credits;
        public final int attempts;
        public final String maxAttemptsText = "3";
        public boolean selected;

        public ModuleTile(String moduleId, String name, int credits, int attempts, boolean selected) {
            this.moduleId = moduleId;
            this.name = name;
            this.credits = credits;
            this.attempts = attempts;
            this.selected = selected;
        }
    }

    /* Tabelle: Zeilenmodell */
    public static class ChecklistRow {
        private final String areaId;
        private final StringProperty name   = new SimpleStringProperty();
        private final StringProperty points = new SimpleStringProperty();
        private final boolean isTotal;

        public ChecklistRow(String areaId, String name, int earned, String requiredDisplay, boolean isTotal) {
            this.areaId = areaId;
            this.name.set(name);
            this.points.set(earned + "  |  " + requiredDisplay);
            this.isTotal = isTotal;
        }
        public StringProperty nameProperty()   { return name; }
        public StringProperty pointsProperty() { return points; }
        public boolean isTotal()               { return isTotal; }
    }
}
