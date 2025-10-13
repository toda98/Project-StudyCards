package de.uniol.studycards.gui.screens.characterrating;

import de.uniol.studycards.gui.dto.CharacteristicDTO;
import de.uniol.studycards.gui.dto.CharSkillEffectLineDTO;

import java.util.List;
import java.util.Map;

public interface ICharacterRatingView {
    void setPresenter(CharacterRatingPresenter presenter);

    void showInfo(String message);
    void showError(String message);

    void setCharacteristics(List<CharacteristicDTO> list);
    void selectCharacteristicByIndex(int index);
    void updateTraitStars(String traitId, int stars);

    void showSelectedCharacteristic(String name, String description);
    void showSelectedTraitEffects(List<CharSkillEffectLineDTO> lines);

    void showSummaryEffects(List<CharSkillEffectLineDTO> linesFlat);
    void showSummarySkillsByType(Map<String, List<CharSkillEffectLineDTO>> byTypeLabel);



}
