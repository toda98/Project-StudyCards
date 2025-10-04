package de.uniol.studycards.gui.screens.characterrating;

import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.dto.CharSkillEffectLineDTO;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CharacterRatingController implements ICharacterRatingView {

    // Linke Spalte
    @FXML private ListView<CharacteristicDTO> listTraits;

    // Mittlere Spalte
    @FXML private Label lblTraitTitle;
    @FXML private TextArea txtTraitDescription;
    @FXML private ListView<String> listTraitEffects;

    // Rechte Spalte
    @FXML private ListView<String> listSummaryEffects;
    @FXML private ListView<String> listSummarySkills; // flach gelistet; byType wird in Textzeilen markiert

    private final ObservableList<CharacteristicDTO> traitData = FXCollections.observableArrayList();
    private final ObservableList<String> traitEffectsData = FXCollections.observableArrayList();
    private final ObservableList<String> summaryEffectsData = FXCollections.observableArrayList();
    private final ObservableList<String> summarySkillsData  = FXCollections.observableArrayList();

    private CharacterRatingPresenter presenter;

    @FXML
    private void initialize() {
        listTraits.setCellFactory(lv -> new ListCell<>() {
            private final Label nameLbl = new Label();
            private final Label star1 = new Label("☆");
            private final Label star2 = new Label("☆");
            private final Label star3 = new Label("☆");
            private final HBox stars = new HBox(4, star1, star2, star3);
            private final HBox root = new HBox(8, nameLbl, new HBox());
            private ChangeListener<Number> starsListener;

            {
                HBox spacer = (HBox) root.getChildren().get(1);
                HBox.setHgrow(spacer, Priority.ALWAYS);
                HBox boxStars = new HBox(stars);
                boxStars.setAlignment(Pos.CENTER_RIGHT);
                root.getChildren().add(boxStars);
                root.setAlignment(Pos.CENTER_LEFT);
                root.setPadding(new Insets(6, 8, 6, 8));
                nameLbl.setMaxWidth(Double.MAX_VALUE);
                nameLbl.setWrapText(true);

                String starStyle = "-fx-font-size: 16px; -fx-cursor: hand;";
                star1.setStyle(starStyle); star2.setStyle(starStyle); star3.setStyle(starStyle);

                star1.setOnMouseClicked(e -> handleStarClick(1));
                star2.setOnMouseClicked(e -> handleStarClick(2));
                star3.setOnMouseClicked(e -> handleStarClick(3));
            }

            private void handleStarClick(int target) {
                CharacteristicDTO dto = getItem();
                if (dto == null || presenter == null) return;
                int current = dto.getStars();
                int newVal = (current == target ? 0 : target);
                presenter.onStarsChanged(dto.getId(), newVal);
            }

            private void renderStars(int starsVal) {
                star1.setText(starsVal >= 1 ? "★" : "☆");
                star2.setText(starsVal >= 2 ? "★" : "☆");
                star3.setText(starsVal >= 3 ? "★" : "☆");
            }

            @Override
            protected void updateItem(CharacteristicDTO item, boolean empty) {
                super.updateItem(item, empty);

                if (starsListener != null && getItem() != item && getItem() != null) {
                    getItem().starsProperty().removeListener(starsListener);
                    starsListener = null;
                }

                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    nameLbl.setText(item.getName());
                    renderStars(item.getStars());

                    if (starsListener == null) {
                        starsListener = (obs, o, n) -> renderStars(n.intValue());
                        item.starsProperty().addListener(starsListener);
                    }
                    setGraphic(root);
                }
            }
        });

        listTraits.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (presenter != null && n != null) presenter.onTraitSelected(n.getId(), n.getName(), n.getDescription());
        });

        listTraitEffects.setItems(traitEffectsData);
        listSummaryEffects.setItems(summaryEffectsData);
        listSummarySkills.setItems(summarySkillsData);

        txtTraitDescription.setEditable(false);
        txtTraitDescription.setWrapText(true);
    }


    /* --- Actions --- */
    @FXML private void onOptionClicked() { showInfo("Optionen sind noch nicht implementiert."); }
    @FXML private void onBackClicked()   { if (presenter != null) presenter.onBackButton(); }
    @FXML private void onHelpClicked()   { if (presenter != null) presenter.onHelpButton(); }
    @FXML private void onRulesClicked()  { showInfo("Spielregeln sind noch nicht implementiert."); }
    @FXML private void onConfirmClicked(){ if (presenter != null) presenter.onConfirmButton(); }


    /* --- View-Interface --- */
    @Override
    public void setCharacteristics(List<CharacteristicDTO> list) {
        traitData.setAll(list);
        listTraits.setItems(traitData);
        listTraits.refresh();
    }

    @Override
    public void selectCharacteristicByIndex(int index) {
        if (index >= 0 && index < traitData.size()) {
            listTraits.getSelectionModel().select(index);
            listTraits.scrollTo(index);
        }
    }

    @Override
    public void showSelectedCharacteristic(String name, String description) {
        lblTraitTitle.setText(name != null ? name : "");
        txtTraitDescription.setText(description != null ? description : "");
    }

    @Override
    public void showSelectedTraitEffects(List<CharSkillEffectLineDTO> lines) {
        traitEffectsData.setAll(format(lines));
        listTraitEffects.refresh();
    }

    @Override
    public void showSummaryEffects(List<CharSkillEffectLineDTO> linesFlat) {
        summaryEffectsData.setAll(format(linesFlat));
        listSummaryEffects.refresh();
    }

    @Override
    public void showSummarySkillsByType(Map<String, List<CharSkillEffectLineDTO>> byTypeLabel) {
        List<String> rows = new ArrayList<>();

        List<CharSkillEffectLineDTO> subj = byTypeLabel.getOrDefault("Fachspezifische Skills", List.of());
        List<CharSkillEffectLineDTO> inter = byTypeLabel.getOrDefault("Überfachliche Skills", List.of());

        if (!subj.isEmpty()) {
            rows.add("=== Fachspezifische Skills ===");
            rows.addAll(format(subj));
        }

        if (!subj.isEmpty() && !inter.isEmpty()) {
            rows.add("");
        }

        if (!inter.isEmpty()) {
            rows.add("=== Überfachliche Skills ===");
            rows.addAll(format(inter));
        }

        summarySkillsData.setAll(rows);
        listSummarySkills.refresh();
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
    public void setPresenter(CharacterRatingPresenter presenter) {
        this.presenter = presenter;
    }

    @Override
    public void updateTraitStars(String traitId, int stars) {
        for (CharacteristicDTO dto : traitData) {
            if (dto.getId().equals(traitId)) {
                dto.setStars(stars);
                break;
            }
        }
    }


    /* ---------- Private Methods ---------- */
    private static List<String> format(List<CharSkillEffectLineDTO> lines) {
        List<String> out = new ArrayList<>();
        if (lines != null) {
            for (CharSkillEffectLineDTO l : lines) {
                String sign = (l.delta >= 0 ? "+" : "");
                out.add(sign + l.delta + " in " + l.skillName);
            }
        }
        return out;
    }
}
