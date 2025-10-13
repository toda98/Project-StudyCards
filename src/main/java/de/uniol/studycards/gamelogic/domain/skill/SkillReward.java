package de.uniol.studycards.gamelogic.domain.skill;

/**
 * Immutable value object representing a skill adjustment (delta) for a given skill id.
 * Positive values increase the skill; negative values decrease it.
 */
public class SkillReward {
    private final String skillRewardId;
    private final int rewardValue;

    /**
     * Creates a skill delta for the given skill identifier.
     *
     * @param skillId     target skill identifier
     * @param rewardValue delta to apply (may be negative)
     */
    public SkillReward(String skillId, int rewardValue) {
        this.skillRewardId = skillId; this.rewardValue = rewardValue;
    }


    // ---------- Getter & Setter ----------
    public String getSkillId() { return skillRewardId; }
    public int getDelta() { return rewardValue; }
}
