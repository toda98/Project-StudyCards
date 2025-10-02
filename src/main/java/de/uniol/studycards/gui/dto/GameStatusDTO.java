package de.uniol.studycards.gui.dto;

import de.uniol.studycards.gui.dto.enums.RoundPhaseTypeDTO;

public class GameStatusDTO {
    private final RoundPhaseTypeDTO phase;
    private final int semester;
    private final int turn;

    public GameStatusDTO(RoundPhaseTypeDTO phase, int semester, int turn) {
        this.phase = phase;
        this.semester = semester;
        this.turn = turn;
    }

    public RoundPhaseTypeDTO getPhase() { return phase; }
    public int getSemester() { return semester; }
    public int getTurn() { return turn; }
}
