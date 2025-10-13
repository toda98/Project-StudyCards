package de.uniol.studycards.gui.screens.characterrating;

import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.dto.CharSkillEffectLineDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;
import de.uniol.studycards.gui.dto.enums.SkillTypeDTO;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;

import java.util.*;

public class CharacterRatingPresenter {
    private final AppFacade app;
    private final ICharacterRatingView view;
    private final SceneManager sceneManager;

    private String selectedTraitId = null;

    public CharacterRatingPresenter(AppFacade app, ICharacterRatingView view, SceneManager sceneManager) {
        this.app = Objects.requireNonNull(app);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        PlayerDTO player = app.getPlayerDtoOrNull();
        if (player == null) {
            view.showError("Kein Spieler vorhanden. Bitte zuerst einen Spielernamen anlegen.");
            sceneManager.back();
            return;
        }
        String playerId = player.getId();

        List<CharacteristicDTO> list = app.listCharacteristicsWithStars(playerId);
        view.setCharacteristics(list);

        if (!list.isEmpty()) {
            CharacteristicDTO first = list.get(0);
            selectedTraitId = first.getId();
            view.selectCharacteristicByIndex(0);
            updateMiddleForTrait(playerId, first.getId(), first.getName(), first.getDescription());
        }

        refreshSummary(playerId);
    }


    // ---------- Actions: Buttons ----------
    public void onTraitSelected(String traitId, String name, String description) {
        PlayerDTO player = app.getPlayerDtoOrNull();
        if (player == null) return;
        selectedTraitId = traitId;
        updateMiddleForTrait(player.getId(), traitId, name, description);
    }

    public void onStarsChanged(String traitId, int newStars) {
        PlayerDTO player = app.getPlayerDtoOrNull();
        if (player == null) return;
        String playerId = player.getId();

        app.setCharacteristicStars(playerId, traitId, newStars);
        view.updateTraitStars(traitId, newStars);

        if (traitId.equals(selectedTraitId)) {
            updateMiddleForTrait(playerId, traitId, null, null);
        }

        refreshSummary(playerId);
    }

    public void onConfirmButton() {
        PlayerDTO player = app.getPlayerDtoOrNull();
        if (player == null) {
            view.showError("Kein Spieler vorhanden.");
            return;
        }
        String playerId = player.getId();

        app.finalizeCharacteristics(playerId);

        try {
            sceneManager.navigateTo(SceneId.SKILL_OVERVIEW, "Skillübersicht");
        } catch (Exception e) {
            view.showError("Navigation fehlgeschlagen: " + e.getMessage());
        }
    }

    public void onBackButton() { sceneManager.back(); }

    public void onHelpButton() {
        view.showInfo("""
                Vergib 0–3 Sterne pro Eigenschaft (0 = nicht gewählt).
                Links klickst du die Sterne. Die Effekte werden in der Mitte
                für die gewählte Eigenschaft und rechts in der Zusammenfassung angezeigt.
                
                Mit „Bestätigen“ werden die Punkte dauerhaft auf deinen Spieler angewandt.
                """);
    }


    // ---------- Private Methods ----------
    private void updateMiddleForTrait(String playerId, String traitId, String nameOrNull, String descOrNull) {
        if (nameOrNull != null || descOrNull != null) {
            view.showSelectedCharacteristic(nameOrNull, descOrNull);
        }
        List<CharSkillEffectLineDTO> effects = app.effectLinesForTrait(traitId, playerId);
        view.showSelectedTraitEffects(effects);
    }

    private void refreshSummary(String playerId) {
        Map<SkillTypeDTO, List<CharSkillEffectLineDTO>> grouped = app.previewDeltasGrouped(playerId);

        List<CharSkillEffectLineDTO> flat = new ArrayList<>();
        for (Map.Entry<SkillTypeDTO, List<CharSkillEffectLineDTO>> e : grouped.entrySet()) flat.addAll(e.getValue());

        // gleiche Skills zusammenfassen
        Map<String, Integer> sumBySkillId = new LinkedHashMap<>();
        Map<String, String>  nameBySkillId = new HashMap<>();
        for (CharSkillEffectLineDTO l : flat) {
            sumBySkillId.merge(l.skillId, l.delta, Integer::sum);
            nameBySkillId.putIfAbsent(l.skillId, l.skillName);
        }
        List<CharSkillEffectLineDTO> flatSummed = new ArrayList<>();
        for (Map.Entry<String, Integer> e : sumBySkillId.entrySet()) {
            flatSummed.add(new CharSkillEffectLineDTO(e.getKey(), nameBySkillId.get(e.getKey()), e.getValue()));
        }
        view.showSummaryEffects(flatSummed);

        Map<String, List<CharSkillEffectLineDTO>> byTypeLabel = new LinkedHashMap<>();
        byTypeLabel.put("Fachspezifische Skills",
                grouped.getOrDefault(SkillTypeDTO.SUBJECT_SPECIFIC, List.of()));
        byTypeLabel.put("Überfachliche Skills",
                grouped.getOrDefault(SkillTypeDTO.INTERDISCIPLINARY, List.of()));
        view.showSummarySkillsByType(byTypeLabel);
    }
}
