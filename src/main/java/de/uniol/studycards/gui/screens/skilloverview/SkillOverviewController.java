package de.uniol.studycards.gui.screens.skilloverview;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class SkillOverviewController implements ISkillOverviewView {

    /* Linker Kasten = fachspezifisch */
    @FXML private TableView<SkillRow> tblSubject;
    @FXML private TableColumn<SkillRow, String> colSubjName;
    @FXML private TableColumn<SkillRow, String> colSubjPoints;

    /* Rechter Kasten = überfachlich */
    @FXML private TableView<SkillRow> tblInter;
    @FXML private TableColumn<SkillRow, String> colInterName;
    @FXML private TableColumn<SkillRow, String> colInterPoints;

    private final ObservableList<SkillRow> subjectData = FXCollections.observableArrayList();
    private final ObservableList<SkillRow> interData    = FXCollections.observableArrayList();

    private SkillOverviewPresenter presenter;

    @FXML
    private void initialize() {
        // Tabellen-Grundsetup
        setupTable(tblSubject, colSubjName, colSubjPoints);
        setupTable(tblInter,   colInterName, colInterPoints);

        colSubjName.setStyle("-fx-padding: 0 0 0 12;");
        colInterName.setStyle("-fx-padding: 0 0 0 12;");
    }


    /* ---------- Actions ---------- */
    @FXML private void onOptionClicked() { showInfo("Optionen sind noch nicht implementiert."); }
    @FXML private void onBackClicked()   { if (presenter != null) presenter.onBackButton(); }
    @FXML private void onHelpClicked()   { if (presenter != null) presenter.onHelpButton(); }
    @FXML private void onNextClicked()   { if (presenter != null) presenter.onNextButton(); }


    /* ---------- View-Interface ---------- */
    @Override
    public void setSubjectItems(List<SkillRow> rows) {
        subjectData.setAll(rows);
        tblSubject.setItems(subjectData);
        tblSubject.refresh();
    }

    @Override
    public void setInterItems(List<SkillRow> rows) {
        interData.setAll(rows);
        tblInter.setItems(interData);
        tblInter.refresh();
    }

    @Override
    public void refreshTables() {
        tblSubject.refresh();
        tblInter.refresh();
    }

    @Override
    public void showInfo(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    @Override
    public void showError(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        a.setHeaderText("Hinweis");
        a.showAndWait();
    }

    @Override
    public void setPresenter(SkillOverviewPresenter presenter) {
        this.presenter = presenter;
    }


    /* ---------- Generate Rows for Skills in TableView ---------- */
    public static class SkillRow {
        private final String skillId;
        private final StringProperty name = new SimpleStringProperty();
        private final IntegerProperty cur  = new SimpleIntegerProperty();
        private final IntegerProperty max  = new SimpleIntegerProperty();
        private final StringProperty pointsText = new SimpleStringProperty();

        public SkillRow(String skillId, String name, int cur, int max) {
            this.skillId = skillId;
            this.name.set(name);
            this.cur.set(cur);
            this.max.set(max);
            recomputeText();
            // Auto-Update Text
            this.cur.addListener((obs, o, n) -> recomputeText());
            this.max.addListener((obs, o, n) -> recomputeText());
        }

        private void recomputeText() {
            // „03 | 10“ Format
            this.pointsText.set(String.format("%02d | %02d", cur.get(), max.get()));
        }

        /* --- Getter & Setter --- */
        public String getSkillId() { return skillId; }
        public void setCurrent(int value) { this.cur.set(value); }
        public void setMax(int value)     { this.max.set(value); }

        public String getName() { return name.get(); }
        public StringProperty nameProperty() { return name; }

        public String getPointsText() { return pointsText.get(); }
        public StringProperty pointsTextProperty() { return pointsText; }
    }

    /* -------- Helper -------- */
    private static void setupTable(TableView<SkillRow> table,
                                   TableColumn<SkillRow, String> colName,
                                   TableColumn<SkillRow, String> colPoints) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPoints.setCellValueFactory(new PropertyValueFactory<>("pointsText"));
        colPoints.setStyle("-fx-alignment: CENTER;");
    }
}
