package de.uniol.studycards.gui.dto;

public class EffectLineDTO {
    public final String skillId;
    public final String skillName;
    public final int delta; // kann negativ sein

    public EffectLineDTO(String skillId, String skillName, int delta) {
        this.skillId = skillId; this.skillName = skillName; this.delta = delta;
    }

    @Override public String toString() {
        String sign = (delta >= 0 ? "+" : "");
        return sign + delta + " in " + skillName;
    }
}
