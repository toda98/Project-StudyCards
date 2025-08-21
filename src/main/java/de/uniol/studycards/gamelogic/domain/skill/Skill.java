package de.uniol.studycards.gamelogic.domain.skill;

public class Skill {
    private final String skillId;
    private final String skillName;
    private final int skillMaxValue;
    private int skillCurrentValue;
    private final SkillType skillType;

    public Skill(String id, String name, int maxValue, int currentValue, SkillType type) {
        this.skillId = id;
        this.skillName = name;
        this.skillMaxValue = maxValue;
        this.skillCurrentValue = currentValue;
        this.skillType = type;
    }

    public void add(int addedValue) {
        skillCurrentValue = Math.max(0, Math.min(skillMaxValue, skillCurrentValue + addedValue));
    }

    // Getter & Setter
    public String getSkillId() { return skillId; }
    public String getSkillName() { return skillName; }
    public int getSkillMaxValue() { return skillMaxValue; }
    public int getSkillCurrentValue() { return skillCurrentValue; }
    public SkillType getType() { return skillType; }
}
