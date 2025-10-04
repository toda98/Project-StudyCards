package de.uniol.studycards.gui.dto;

public class CharSkillEffectLineDTO {
    public final String skillId;
    public final String skillName;
    public final int delta; // kann negativ sein

    public CharSkillEffectLineDTO(String skillId, String skillName, int delta) {
        this.skillId = skillId; this.skillName = skillName; this.delta = delta;
    }

    @Override public String toString() {
        String sign = (delta >= 0 ? "+" : "");
        return sign + delta + " in " + skillName;
    }
}
