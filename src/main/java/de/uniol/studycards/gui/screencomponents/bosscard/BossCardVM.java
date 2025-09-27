package de.uniol.studycards.gui.screencomponents.bosscard;

import javafx.beans.property.*;

public class BossCardVM {
    private final StringProperty name = new SimpleStringProperty("");
    private final StringProperty description = new SimpleStringProperty("");
    private final StringProperty effectsText = new SimpleStringProperty("");
    private final StringProperty imageUrl = new SimpleStringProperty("");

    public BossCardVM() {}

    public BossCardVM(String name, String description, String effectsText, String imageUrl) {
        this.name.set(name);
        this.description.set(description);
        this.effectsText.set(effectsText);
        this.imageUrl.set(imageUrl);
    }

    public StringProperty nameProperty() { return name; }
    public StringProperty descriptionProperty() { return description; }
    public StringProperty effectsTextProperty() { return effectsText; }
    public StringProperty imageUrlProperty() { return imageUrl; }

    public String getName() { return name.get(); }
    public String getDescription() { return description.get(); }
    public String getEffectsText() { return effectsText.get(); }
    public String getImageUrl() { return imageUrl.get(); }
}
