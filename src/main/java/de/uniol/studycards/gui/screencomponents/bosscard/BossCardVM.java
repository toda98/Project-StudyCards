package de.uniol.studycards.gui.screencomponents.bosscard;

import de.uniol.studycards.gui.dto.ChoiceGroupDTO;
import javafx.beans.property.*;

import java.util.List;

/**
 * View model for a boss card in the GUI.
 * Exposes JavaFX-observable properties (name, description, effectsText, imageUrl)
 */
public class BossCardVM {
    private final StringProperty name = new SimpleStringProperty("");
    private final StringProperty description = new SimpleStringProperty("");
    private final StringProperty effectsText = new SimpleStringProperty("");
    private final StringProperty imageUrl = new SimpleStringProperty("");

    private final List<ChoiceGroupDTO> choiceGroups;

    public BossCardVM(String name, String description, String effectsText, String imageUrl,
                      List<ChoiceGroupDTO> choiceGroups) {
        this.name.set(name);
        this.description.set(description);
        this.effectsText.set(effectsText);
        this.imageUrl.set(imageUrl);
        this.choiceGroups = (choiceGroups == null) ? List.of() : List.copyOf(choiceGroups);
    }


    // ---------- For Live Updates ----------
    public StringProperty nameProperty() { return name; }
    public StringProperty descriptionProperty() { return description; }
    public StringProperty effectsTextProperty() { return effectsText; }
    public StringProperty imageUrlProperty() { return imageUrl; }


    // ---------- Getter & Setter ----------
    public String getName() { return name.get(); }
    public String getDescription() { return description.get(); }
    public String getEffectsText() { return effectsText.get(); }
    public String getImageUrl() { return imageUrl.get(); }

    public List<ChoiceGroupDTO> getChoiceGroups() { return choiceGroups; }
}
