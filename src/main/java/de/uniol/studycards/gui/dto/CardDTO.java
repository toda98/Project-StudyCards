package de.uniol.studycards.gui.dto;

import java.util.ArrayList;
import java.util.List;

public class CardDTO {
    private final String id;
    private final String name;
    private final String description;
    private final int energyCost;
    private final String imagePath;

    private final List<CardEffectLineDTO> effects;
    private final List<ChoiceGroupDTO> choiceGroups;

    public CardDTO(String id, String name, String description, int energyCost,
                   String imagePath, List<CardEffectLineDTO> effects) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.energyCost = energyCost;
        this.imagePath = imagePath;
        this.effects = effects;
        this.choiceGroups = List.of();
    }

    public CardDTO(String id, String name, String description, int energyCost,
                   String imagePath, List<CardEffectLineDTO> effects,
                   List<ChoiceGroupDTO> choiceGroups) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.energyCost = energyCost;
        this.imagePath = imagePath;
        this.effects = (effects == null) ? List.of() : List.copyOf(effects);
        this.choiceGroups = (choiceGroups == null) ? List.of() : List.copyOf(choiceGroups);
    }

    public String getCardId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getEnergyCost() { return energyCost; }
    public String getImagePath() { return imagePath; }
    public List<CardEffectLineDTO> getEffects() { return effects; }
    public List<ChoiceGroupDTO> getChoiceGroups() { return choiceGroups; }
}
