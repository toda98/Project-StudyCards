package de.uniol.studycards.gui.screens.characterrating;

import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.dto.CharSkillEffectLineDTO;

import java.util.List;
import java.util.Map;

public interface ICharacterRatingView {
    // ---------- linke Spalte (Bewertung der Charaktereigenschaften) ----------
    void setCharacteristics(List<CharacteristicDTO> list);
    void selectCharacteristicByIndex(int index);
    void updateTraitStars(String traitId, int stars);

    // ---------- mittlere Spalte (für die selektierte Charaktereigenschaften) ----------
    void showSelectedCharacteristic(String name, String description);
    void showSelectedTraitEffects(List<CharSkillEffectLineDTO> lines);

    // ---------- rechte Spalte (Zusammenfassung) ----------
    void showSummaryEffects(List<CharSkillEffectLineDTO> linesFlat);
    void showSummarySkillsByType(Map<String, List<CharSkillEffectLineDTO>> byTypeLabel);

    // ---------- Extra-UI ----------
    void showInfo(String message);
    void showError(String message);
    void setPresenter(CharacterRatingPresenter presenter);
}
