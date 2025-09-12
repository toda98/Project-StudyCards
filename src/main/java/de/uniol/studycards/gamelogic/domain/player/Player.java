package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

/** Player aggregate holding resources, skills, field of study, and flags. */
public class Player {
    private String playerId;
    private String playerName;
    private FieldOfStudy fieldOfStudy;
    private ResourcePlayer energy;
    private ResourcePlayer stresslevel;
    private Skill[] skillSet;
    private Characteristic[] characteristicSet;

    private boolean stressMaxed;

    public Player(ResourcePlayer energy, ResourcePlayer stresslevel) {
        this.energy = energy;
        this.stresslevel = stresslevel;
    }

    /**
     * Applies an operator with a value to the specified player resource.
     * Throws {@link IllegalArgumentException} on division by zero.
     * Sets {@code stressMaxed} if STRESS reaches its maximum.
     */
    public void applyToCurrentResource(ResourceType type, OperatorType op, int value) {
        ResourcePlayer affectedResource = get(type);
        switch (op) {
            case ADDITION   -> affectedResource.increaseBy( value);
            case SUBTRACTION   -> affectedResource.increaseBy(-value);
            case MULTIPLICATION   -> affectedResource.setCurrent(affectedResource.getCurrent() * value);
            case DIVISION     -> {
                if (value == 0) throw new IllegalArgumentException("Division by zero");
                affectedResource.setCurrent(affectedResource.getCurrent() / value);
            }
        }

        // Flag when stress hits or exceeds max
        if (type == ResourceType.STRESS && affectedResource.getCurrent() >= affectedResource.getMax()) {
            stressMaxed = true;
        }
    }

    public boolean hasSkill(String skillName) {
        // Check in skillSet, if skill is there
        return false;
    }

    public boolean isStressMaxed() {
        return stressMaxed;
    }

    /**
     * Adds points to the given skill by id.
     * Throws {@link IllegalStateException} if the skill is not present on the player.
     */
    public void addSkillPoints(String skillId, int delta) {
        Skill skill = getSkillById(skillId);
        if (skill == null) throw new IllegalStateException("Skill not found on player: " + skillId);
        skill.add(delta);
    }

    // Getter & Setter
    /**
     * Returns the resource instance for the given type.
     * Throws {@link IllegalArgumentException} for non-player resource types.
     */
    public ResourcePlayer get(ResourceType type) {
        return switch (type) {
            case ENERGY -> energy;
            case STRESS -> stresslevel;
            default -> throw new IllegalArgumentException("Not a player resource: " + type);
        };
    }

    public String getPlayerName() {
        return playerName;
    }
    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }
    public FieldOfStudy getFieldOfStudy() {
        return fieldOfStudy;
    }
    public void setFieldOfStudy(FieldOfStudy fieldOfStudy) {
        this.fieldOfStudy = fieldOfStudy;
    }
    public void setSkillSet(Skill[] skills) { this.skillSet = skills; }
    public Skill[] getSkillSet() { return skillSet; }
    public void setCharacteristicSet(Characteristic[] cs) { this.characteristicSet = cs; }
    public Characteristic[] getCharacteristicSet() { return characteristicSet; }
    public String getPlayerId() {
        return playerId;
    }
    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public Skill getSkillById(String id) {
        if (skillSet == null) return null;
        for (Skill skills : skillSet) if (skills.getSkillId().equals(id)) return skills;
        return null;
    }
}
