package de.uniol.studycards.gui.screens.studymoduleoverview;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.*;

public class StudyModuleOverviewController implements IStudyModuleOverviewView {

    @FXML private VBox boxAreas;
    @FXML private VBox boxFilters;

    @FXML private CheckBox chkShowBase;
    @FXML private CheckBox chkShowAdvanced;
    @FXML private CheckBox chkShowSpecialization;
    @FXML private CheckBox chkShowProf;
    @FXML private CheckBox chkShowPrac;
    @FXML private CheckBox chkShowBam;

    @FXML private CheckBox chkHidePassed;
    @FXML private CheckBox chkHideFulfilledAreas;

    private StudyModuleOverviewPresenter presenter;
    private final Set<String> selected = new LinkedHashSet<>();

    @FXML
    private void initialize() {
        // Filter-Listener
        if (chkShowBase != null) chkShowBase.selectedProperty().addListener((o, a, b) -> onFilterChanged());
        if (chkShowAdvanced != null) chkShowAdvanced.selectedProperty().addListener((o, a, b) -> onFilterChanged());
        if (chkShowSpecialization != null) chkShowSpecialization.selectedProperty().addListener((o, a, b) -> onFilterChanged());
        if (chkShowProf != null) chkShowProf.selectedProperty().addListener((o, a, b) -> onFilterChanged());
        if (chkShowPrac != null) chkShowPrac.selectedProperty().addListener((o, a, b) -> onFilterChanged());
        if (chkShowBam != null) chkShowBam.selectedProperty().addListener((o, a, b) -> onFilterChanged());

        if (chkHidePassed != null)   chkHidePassed.selectedProperty().addListener((o, a, b) -> onFilterChanged());
        if (chkHideFulfilledAreas != null) chkHideFulfilledAreas.selectedProperty().addListener((o, a, b) -> onFilterChanged());
    }

    private void onFilterChanged() {
        if (presenter != null) presenter.onFilterChanged(
                chkShowBase.isSelected(),
                chkShowAdvanced.isSelected(),
                chkShowSpecialization.isSelected(),
                chkShowProf.isSelected(),
                chkShowPrac.isSelected(),
                chkShowBam.isSelected(),
                chkHidePassed.isSelected(),
                chkHideFulfilledAreas.isSelected()
        );
    }


    // ---------- Buttons ----------
    @FXML private void onOptionClicked()  { showInfo("Optionen sind noch nicht implementiert."); }
    @FXML private void onBackClicked()    { if (presenter != null) presenter.onBack(); }
    @FXML private void onHelpClicked()    { if (presenter != null) presenter.onHelp(); }
    @FXML private void onConfirmClicked() {
        if (presenter != null) presenter.onConfirm(new ArrayList<>(selected));
    }


    // ---------- View-Interface ----------
    @Override
    public void renderAreas(List<AreaBlock> blocks) {
        boxAreas.getChildren().clear();

        for (AreaBlock b : blocks) {
            // Header (Name links, KP rechts)
            HBox header = new HBox();
            header.setPadding(new Insets(4, 8, 4, 8));
            header.setSpacing(8);
            Label lblName = new Label(b.areaTitle);
            lblName.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
            Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

            // FIX: Anzeige nutzt jetzt requiredDisplay (String)
            Label lblKP = new Label(String.format("%d | %s", b.earned, b.requiredDisplay));
            lblKP.setStyle("-fx-font-size: 16px; -fx-alignment: CENTER-RIGHT;");
            header.getChildren().addAll(lblName, spacer, lblKP);

            // Grid/Flow für Module
            FlowPane flow = new FlowPane();
            flow.setHgap(8);
            flow.setVgap(8);
            flow.setPadding(new Insets(8, 8, 12, 8));
            flow.setPrefWrapLength(900);

            // LOGIK: Erfüllung gegen requiredForTotal prüfen
            boolean areaFulfilled = (b.requiredForTotal > 0) && (b.earned >= b.requiredForTotal);

            for (ModuleTile t : b.tiles) {
                Button btn = new Button();
                btn.setPrefWidth(180);
                btn.setPrefHeight(50);
                btn.setWrapText(true);
                btn.setFocusTraversable(false);

                String text = t.moduleId + " | " + t.attempts + " / " + t.maxAttemptsText + " | " + t.credits + " KP";
                btn.setText(text);
                btn.setStyle("-fx-alignment: CENTER_LEFT; -fx-padding: 8 12;");

                String baseStyle = "-fx-background-radius: 8; -fx-border-radius: 8;";
                if (t.passed) {
                    btn.setDisable(true);
                    btn.setStyle(baseStyle + " -fx-background-color: -fx-shadow-highlight-color, #5cb85c;");
                } else if (areaFulfilled && !t.selected) {
                    btn.setDisable(true);
                    btn.setStyle(baseStyle + " -fx-background-color: #cfe9cf;");
                } else if (t.selected) {
                    btn.setStyle(baseStyle + " -fx-background-color: #3498db; -fx-text-fill: white;");
                } else {
                    btn.setStyle(baseStyle + " -fx-background-color: white;");
                }

                btn.setOnAction(ev -> {
                    if (btn.isDisable()) return;

                    boolean wasSelected = selected.contains(t.moduleId);
                    if (wasSelected) {
                        selected.remove(t.moduleId);
                        t.selected = false;
                    } else {
                        selected.add(t.moduleId);
                        t.selected = true;
                    }
                    if (t.selected) {
                        btn.setStyle(baseStyle + " -fx-background-color: #3498db; -fx-text-fill: white;");
                    } else {
                        btn.setStyle(baseStyle + " -fx-background-color: white;");
                    }
                });

                flow.getChildren().add(btn);
            }

            VBox areaBox = new VBox(4, header, flow);
            areaBox.setBorder(new Border(new BorderStroke(Color.LIGHTGRAY, BorderStrokeStyle.SOLID,
                    new CornerRadii(8), new BorderWidths(1))));
            areaBox.setPadding(new Insets(6, 6, 6, 6));

            boxAreas.getChildren().add(areaBox);
        }
    }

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

    @Override
    public void setPresenter(StudyModuleOverviewPresenter presenter) {
        this.presenter = presenter;
    }

    /* ---------- VM für Render ---------- */
    public static final class AreaBlock {
        public final String areaId;
        public final String areaTitle;
        public final String curriculumTypeId;

        public final int earned;

        // NEU: beides mitgeben
        public final int requiredForTotal;
        public final String requiredDisplay;

        public final List<ModuleTile> tiles;

        public AreaBlock(String areaId,
                         String areaTitle,
                         String curriculumTypeId,
                         int earned,
                         int requiredForTotal,
                         String requiredDisplay,
                         List<ModuleTile> tiles) {
            this.areaId = areaId;
            this.areaTitle = areaTitle;
            this.curriculumTypeId = curriculumTypeId;
            this.earned = earned;
            this.requiredForTotal = requiredForTotal;
            this.requiredDisplay = requiredDisplay;
            this.tiles = tiles;
        }
    }

    public static final class ModuleTile {
        public final String moduleId;
        public final int credits;
        public final int attempts;
        public final boolean passed;
        public final String maxAttemptsText = "3";
        public boolean selected;

        public ModuleTile(String moduleId, int credits, int attempts, boolean passed, boolean selected) {
            this.moduleId = moduleId;
            this.credits = credits;
            this.attempts = attempts;
            this.passed = passed;
            this.selected = selected;
        }
    }
}
