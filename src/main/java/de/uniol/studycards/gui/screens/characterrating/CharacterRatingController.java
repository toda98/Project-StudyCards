package de.uniol.studycards.gui.screens.characterrating;

import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.dto.CharSkillEffectLineDTO;
import de.uniol.studycards.gui.screencomponents.characterrating.CharacteristicCell;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CharacterRatingController implements ICharacterRatingView {

    // ---------- Linke Spalte ----------
    @FXML private ListView<CharacteristicDTO> listTraits;

    // ---------- Mittlere Spalte ----------
    @FXML private Label lblTraitTitle;
    @FXML private TextArea txtTraitDescription;
    @FXML private ListView<String> listTraitEffects;

    // ---------- Rechte Spalte ----------
    @FXML private ListView<String> listSummaryEffects;
    @FXML private ListView<String> listSummarySkills;


    // ---------- For Live Updates ----------
    private final ObservableList<CharacteristicDTO> traitData = FXCollections.observableArrayList();
    private final ObservableList<String> traitEffectsData = FXCollections.observableArrayList();
    private final ObservableList<String> summaryEffectsData = FXCollections.observableArrayList();
    private final ObservableList<String> summarySkillsData  = FXCollections.observableArrayList();

    private CharacterRatingPresenter presenter;

    @FXML
    private void initialize() {
        listTraits.setCellFactory(lv -> new CharacteristicCell(presenter));

        listTraits.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (presenter != null && n != null) {
                presenter.onTraitSelected(n.getId(), n.getName(), n.getDescription());
            }
        });

        listTraitEffects.setItems(traitEffectsData);
        listSummaryEffects.setItems(summaryEffectsData);
        listSummarySkills.setItems(summarySkillsData);

        txtTraitDescription.setEditable(false);
        txtTraitDescription.setWrapText(true);
    }


    // ---------- Actions ----------
    @FXML private void onOptionClicked() { showInfo("Optionen sind noch nicht implementiert."); }
    @FXML private void onBackClicked()   { if (presenter != null) presenter.onBackButton(); }
    @FXML private void onHelpClicked()   { if (presenter != null) presenter.onHelpButton(); }
    @FXML private void onRulesClicked()  { showInfo("Spielregeln sind noch nicht implementiert."); }
    @FXML private void onConfirmClicked(){ if (presenter != null) presenter.onConfirmButton(); }


    // ---------- View-Interface ----------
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
        listTraits.setCellFactory(lv -> new CharacteristicCell(this.presenter));
        listTraits.refresh();
    }

    @Override
    public void updateTraitStars(String traitId, int stars) {
        for (int i = 0; i < traitData.size(); i++) {
            CharacteristicDTO dto = traitData.get(i);
            if (dto.getId().equals(traitId)) {
                dto.setStars(stars);
                listTraits.refresh();
                break;
            }
        }
    }


    // ---------- Private Methods ----------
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
