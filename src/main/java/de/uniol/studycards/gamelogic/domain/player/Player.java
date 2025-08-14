package de.uniol.studycards.gamelogic.domain.player;

import de.uniol.studycards.gamelogic.domain.characteristic.Characteristic;
import de.uniol.studycards.gamelogic.domain.effect.OperatorType;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import de.uniol.studycards.gamelogic.domain.resource.ResourcePlayer;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;
import de.uniol.studycards.gamelogic.domain.skill.Skill;

public class Player {
    private String name;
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

    public void applyToCurrentRessource(ResourceType type, OperatorType op, int value) {
        ResourcePlayer affectedResource = get(type);
        switch (op) {
            case ADDITION   -> affectedResource.increaseBy( value);
            case SUBTRACT   -> affectedResource.increaseBy(-value);
            case MULTIPLY   -> affectedResource.setCurrent(affectedResource.getCurrent() * value);
            case DIVIDE     -> {
                if (value == 0) throw new IllegalArgumentException("Division by zero");
                affectedResource.setCurrent(affectedResource.getCurrent() / value);
            }
        }

        if (type == ResourceType.STRESSLEVEL && affectedResource.getCurrent() >= affectedResource.getMax()) {
            stressMaxed = true;
        }
    }

    // Getter Methods
    public ResourcePlayer get(ResourceType type) {
        return switch (type) {
            case ENERGY -> energy;
            case STRESSLEVEL -> stresslevel;
            default -> throw new IllegalArgumentException("Not a player resource: " + type);
        };
    }

    public boolean isStressMaxed() {
        return stressMaxed;
    }
}
