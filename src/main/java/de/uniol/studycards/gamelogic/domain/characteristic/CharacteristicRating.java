package de.uniol.studycards.gamelogic.domain.characteristic;

public class CharacteristicRating {
    private final String characteristicId;
    private final int stars;

    public CharacteristicRating(String characteristicId, int stars) {
        this.characteristicId = characteristicId;
        this.stars = Math.max(0, Math.min(3, stars));
    }



    // Getter & Setter
    public String getCharacteristicRatingId() { return characteristicId; }
    public int getCharacteristicStars() { return stars; }
}
