package de.uniol.studycards.gui.dto;

public class LearnBreakdownDTO {
    private final String moduleId;
    private final int delta; // z. B. +2 oder -1
    private final String source; // "Player" oder "Boss"

    public LearnBreakdownDTO(String moduleId, int delta, String source) {
        this.moduleId = moduleId;
        this.delta = delta;
        this.source = source;
    }


    // ---------- Getter & Setter ----------
    public String getModuleId() { return moduleId; }
    public int getDelta() { return delta; }
    public String getSource() { return source; }
}
