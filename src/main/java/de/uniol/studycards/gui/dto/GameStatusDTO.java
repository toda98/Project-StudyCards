package de.uniol.studycards.gui.dto;

import de.uniol.studycards.gamelogic.RoundPhaseType;

public class GameStatusDTO {
    private final String phase;
    private final int turn;

    public GameStatusDTO(String phase, int turn) {
        this.phase = phase;
        this.turn = turn;
    }

    public String getPhase() { return phase; }
    public int getTurn() { return turn; }
}
