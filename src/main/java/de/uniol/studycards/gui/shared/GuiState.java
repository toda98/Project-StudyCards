package de.uniol.studycards.gui.shared;

import de.uniol.studycards.gui.dto.*;

public class GuiState {
    private PlayerDTO player;
    private FieldOfStudyDTO fieldOfStudy;
    private CharacteristicDTO characteristic;
    private EffectLineDTO effectLine;
    private SkillDTO skills;

    public PlayerDTO getPlayer() { return player; }
    public void setPlayer(PlayerDTO player) { this.player = player; }

    public FieldOfStudyDTO getFieldOfStudy() { return fieldOfStudy; }
    public void setFieldOfStudy(FieldOfStudyDTO fos) { this.fieldOfStudy = fos; }

    public CharacteristicDTO getCharacteristic() { return characteristic; }
    public void setCharacteristic(CharacteristicDTO characteristic) { this.characteristic = characteristic; }

    public EffectLineDTO getEffectLine() { return effectLine; }
    public void setEffectLine(EffectLineDTO effectLine) { this.effectLine = effectLine; }

    public SkillDTO getSkills() { return skills; }
    public void setSkills(SkillDTO skills) { this.skills = skills; }
}
