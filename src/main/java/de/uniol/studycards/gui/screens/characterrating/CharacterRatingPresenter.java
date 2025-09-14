package de.uniol.studycards.gui.screens.characterrating;

import de.uniol.studycards.gamelogic.domain.player.Player;
import de.uniol.studycards.gui.common.AppFacade;
import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.dto.EffectLineDTO;
import de.uniol.studycards.gamelogic.domain.skill.SkillType;
import de.uniol.studycards.gui.scene.SceneId;
import de.uniol.studycards.gui.scene.SceneManager;
import de.uniol.studycards.gui.shared.GuiState;

import java.util.*;

public class CharacterRatingPresenter {

    private final GuiState state;
    private final AppFacade app;
    private final ICharacterRatingView view;
    private final SceneManager sceneManager;

    private String selectedTraitId = null;

    public CharacterRatingPresenter(GuiState state, AppFacade app,
                                    ICharacterRatingView view, SceneManager sceneManager) {
        this.state = Objects.requireNonNull(state);
        this.app = Objects.requireNonNull(app);
        this.view = Objects.requireNonNull(view);
        this.sceneManager = Objects.requireNonNull(sceneManager);
    }

    public void onInit() {
        Player player = app.getRuntimePlayerOrNull();
        if (player == null) {
            view.showError("Kein Spieler vorhanden. Bitte zuerst einen Spielernamen anlegen.");
            sceneManager.back();
            return;
        }
        String playerId = player.getPlayerId();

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

    public void onTraitSelected(String traitId, String name, String description) {
        Player player = app.getRuntimePlayerOrNull();
        if (player == null) return;
        selectedTraitId = traitId;
        updateMiddleForTrait(player.getPlayerId(), traitId, name, description);
    }

    public void onStarsChanged(String traitId, int newStars) {
        Player player = app.getRuntimePlayerOrNull();
        if (player == null) return;
        String playerId = player.getPlayerId();

        app.setCharacteristicStars(playerId, traitId, newStars);
        view.updateTraitStars(traitId, newStars);

        if (traitId.equals(selectedTraitId)) {
            updateMiddleForTrait(playerId, traitId, null, null);
        }

        refreshSummary(playerId);
    }

    public void onConfirm() {
        Player player = app.getRuntimePlayerOrNull();
        if (player == null) {
            view.showError("Kein Spieler vorhanden.");
            return;
        }
        String playerId = player.getPlayerId();

        Map<String, Integer> applied = app.finalizeCharacteristics(playerId);
        if (applied == null || applied.isEmpty()) {
            view.showInfo("Keine Änderungen angewendet.");
        }

        try {
            sceneManager.navigateTo(SceneId.SKILL_OVERVIEW, "Skillübersicht");
        } catch (Exception e) {
            view.showError("Navigation fehlgeschlagen: " + e.getMessage());
        }
    }

    public void onBack() { sceneManager.back(); }

    public void onHelp() {
        view.showInfo("""
                Vergib 0–3 Sterne pro Eigenschaft (0 = nicht gewählt).
                Links klickst du die Sterne. Die Effekte werden in der Mitte
                für die gewählte Eigenschaft und rechts in der Zusammenfassung angezeigt.
                
                Mit „Bestätigen“ werden die Punkte dauerhaft auf deinen Spieler angewandt.
                """);
    }

    /* ---------- Private Methods ---------- */
    private void updateMiddleForTrait(String playerId, String traitId, String nameOrNull, String descOrNull) {
        if (nameOrNull != null || descOrNull != null) {
            view.showSelectedCharacteristic(nameOrNull, descOrNull);
        }
        List<EffectLineDTO> effects = app.effectLinesForTrait(traitId, playerId);
        view.showSelectedTraitEffects(effects);
    }

    private void refreshSummary(String playerId) {
        Map<SkillType, List<EffectLineDTO>> grouped = app.previewDeltasGrouped(playerId);

        List<EffectLineDTO> flat = new ArrayList<>();
        for (Map.Entry<SkillType, List<EffectLineDTO>> e : grouped.entrySet()) flat.addAll(e.getValue());

        // gleiche Skills zusammenfassen
        Map<String, Integer> sumBySkillId = new LinkedHashMap<>();
        Map<String, String>  nameBySkillId = new HashMap<>();
        for (EffectLineDTO l : flat) {
            sumBySkillId.merge(l.skillId, l.delta, Integer::sum);
            nameBySkillId.putIfAbsent(l.skillId, l.skillName);
        }
        List<EffectLineDTO> flatSummed = new ArrayList<>();
        for (Map.Entry<String, Integer> e : sumBySkillId.entrySet()) {
            flatSummed.add(new EffectLineDTO(e.getKey(), nameBySkillId.get(e.getKey()), e.getValue()));
        }
        view.showSummaryEffects(flatSummed);

        Map<String, List<EffectLineDTO>> byTypeLabel = new LinkedHashMap<>();
        for (Map.Entry<SkillType, List<EffectLineDTO>> e : grouped.entrySet()) {
            String label = (e.getKey() == SkillType.SUBJECT_SPECIFIC)
                    ? "Fachspezifische Skills" : "Überfachliche Skills";
            byTypeLabel.put(label, e.getValue());
        }
        view.showSummarySkillsByType(byTypeLabel);
    }
}
