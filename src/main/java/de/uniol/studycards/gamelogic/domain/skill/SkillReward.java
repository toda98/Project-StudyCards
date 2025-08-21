package de.uniol.studycards.gamelogic.domain.skill;

public class SkillReward {
    private final String skillRewardId;
    private final int rewardValue;

    public SkillReward(String skillId, int rewardValue) {
        this.skillRewardId = skillId; this.rewardValue = rewardValue;
    }
    public String getSkillId() { return skillRewardId; }
    public int getDelta() { return rewardValue; }
}
