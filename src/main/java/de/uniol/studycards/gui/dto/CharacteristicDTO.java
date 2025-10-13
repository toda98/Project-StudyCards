package de.uniol.studycards.gui.dto;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

public class CharacteristicDTO {
    private final String id;
    private final String name;
    private final String description;
    private final IntegerProperty stars = new SimpleIntegerProperty(0);

    public CharacteristicDTO(String id, String name, String description, int stars) {
        this.id = id; this.name = name; this.description = description;
        this.stars.set(stars);
    }


    // ---------- Getter & Setter ----------
    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }

    public int getStars() { return stars.get(); }
    public void setStars(int v) { stars.set(v); }
    public IntegerProperty starsProperty() { return stars; }
}
