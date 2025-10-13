package de.uniol.studycards.gamelogic.domain.characteristic;

/**
 * Immutable metadata for a characteristic: id, display name, and description.
 */
public class Characteristic {
    private final String characteristicId;
    private final String characteristicName;
    private final String characteristicDescription;

    public Characteristic(String id, String name, String description) {
        this.characteristicId = id; this.characteristicName = name; this.characteristicDescription = description;
    }


    // ---------- Getter & Setter ----------
    public String getCharacteristicId() { return characteristicId; }
    public String getCharacteristicName() { return characteristicName; }
    public String getCharacteristicDescription() { return characteristicDescription; }
}
