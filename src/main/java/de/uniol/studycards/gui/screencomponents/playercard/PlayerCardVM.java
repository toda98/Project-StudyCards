package de.uniol.studycards.gui.screencomponents.playercard;

import de.uniol.studycards.gui.dto.ChoiceGroupDTO;
import javafx.beans.property.*;

import java.util.ArrayList;
import java.util.List;

public class PlayerCardVM {
    private final StringProperty cardId = new SimpleStringProperty("");
    private final StringProperty name = new SimpleStringProperty("");
    private final IntegerProperty energyCost = new SimpleIntegerProperty(0);
    private final StringProperty description = new SimpleStringProperty("");
    private final StringProperty effectsText = new SimpleStringProperty("");
    private final StringProperty imageUrl = new SimpleStringProperty(""); // optional

    private final List<ChoiceGroupDTO> choiceGroups;


    public PlayerCardVM(String cardId, String name, int energyCost, String description, String effectsText, String imageUrl) {
        this.cardId.set(cardId);
        this.name.set(name);
        this.energyCost.set(energyCost);
        this.description.set(description);
        this.effectsText.set(effectsText);
        this.imageUrl.set(imageUrl);
        this.choiceGroups = List.of();
    }

    public PlayerCardVM(String cardId, String name, int energyCost, String description,
                        String effectsText, String imageUrl, List<ChoiceGroupDTO> choiceGroups) {
        this.cardId.set(cardId);
        this.name.set(name);
        this.energyCost.set(energyCost);
        this.description.set(description);
        this.effectsText.set(effectsText);
        this.imageUrl.set(imageUrl);
        this.choiceGroups = (choiceGroups == null) ? List.of() : List.copyOf(choiceGroups);
    }

    public StringProperty cardIdProperty() { return cardId; }
    public String getCardId() { return cardId.get(); }
    public StringProperty nameProperty() { return name; }
    public IntegerProperty energyCostProperty() { return energyCost; }
    public StringProperty descriptionProperty() { return description; }
    public StringProperty effectsTextProperty() { return effectsText; }
    public StringProperty imageUrlProperty() { return imageUrl; }

    public String getName() { return name.get(); }
    public int getEnergyCost() { return energyCost.get(); }
    public String getDescription() { return description.get(); }
    public String getEffectsText() { return effectsText.get(); }
    public String getImageUrl() { return imageUrl.get(); }

    public List<ChoiceGroupDTO> getChoiceGroups() { return choiceGroups; }
}
