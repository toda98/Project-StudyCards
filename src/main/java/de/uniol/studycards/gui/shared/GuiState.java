package de.uniol.studycards.gui.shared;

import de.uniol.studycards.gui.dto.FieldOfStudyDTO;
import de.uniol.studycards.gui.dto.PlayerDTO;

public class GuiState {
    private PlayerDTO player;
    private FieldOfStudyDTO fieldOfStudy;

    public PlayerDTO getPlayer() { return player; }
    public void setPlayer(PlayerDTO p) { this.player = p; }

    public FieldOfStudyDTO getFieldOfStudy() { return fieldOfStudy; }
    public void setFieldOfStudy(FieldOfStudyDTO f) { this.fieldOfStudy = f; }
}
