package de.uniol.studycards.gamelogic.domain.skill;

import static de.uniol.studycards.gamelogic.common.Clamp.clampToRange;

/**
 * Skill with a bounded integer value in the range {@code [0, skillMaxValue]}.
 * <p>
 * Note: The constructor does <em>not</em> clamp the initial value; callers must ensure it
 * is within range. The {@link #add(int)} method applies saturation to {@code [0, max]}.
 * </p>
 */
public class Skill {
    private final String skillId;
    private final String skillName;
    private final int skillMaxValue;
    private int skillCurrentValue;
    private final SkillType skillType;

    /**
     * Creates a skill with the given identifiers and bounds.
     * The initial {@code currentValue} is accepted as-is (no clamping).
     *
     * @param id            stable skill identifier
     * @param name          display name
     * @param maxValue      inclusive upper bound for the value
     * @param currentValue  initial value (caller must ensure {@code 0 <= currentValue <= maxValue})
     * @param type          skill category
     */
    public Skill(String id, String name, int maxValue, int currentValue, SkillType type) {
        this.skillId = id;
        this.skillName = name;
        this.skillMaxValue = maxValue;
        this.skillCurrentValue = currentValue;
        this.skillType = type;
    }

    /**
     * Adds {@code addedValue} (may be negative) and clamps the result to {@code [0, skillMaxValue]}.
     */
    public void add(int addedValue) {
        skillCurrentValue = clampToRange(skillCurrentValue + addedValue, 0, skillMaxValue);
    }

    // Getter & Setter
    public String getSkillId() { return skillId; }
    public String getSkillName() { return skillName; }
    public int getSkillMaxValue() { return skillMaxValue; }
    public int getSkillCurrentValue() { return skillCurrentValue; }
    public SkillType getType() { return skillType; }
}
