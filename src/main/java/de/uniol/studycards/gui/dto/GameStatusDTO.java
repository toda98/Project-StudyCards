package de.uniol.studycards.gui.dto;

import de.uniol.studycards.gui.dto.enums.RoundPhaseTypeDTO;

public class GameStatusDTO {
    private final RoundPhaseTypeDTO phase;
    private final int semester;
    private final int turn;
    private final int lectureBlock;

    public GameStatusDTO(RoundPhaseTypeDTO phase, int semester, int turn, int lectureBlock) {
        this.phase = phase;
        this.semester = semester;
        this.turn = turn;
        this.lectureBlock = lectureBlock;
    }


    // ---------- Getter & Setter ----------
    public RoundPhaseTypeDTO getPhase() { return phase; }
    public int getSemester() { return semester; }
    public int getTurn() { return turn; }
    public int getLectureBlock() { return lectureBlock; }
}
