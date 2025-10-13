package de.uniol.studycards.gamelogic.domain.characteristic;

import static de.uniol.studycards.gamelogic.util.Clamp.clampToRange;

/**
 * Immutable value object representing a star rating for a characteristic.
 * Stars are clamped to the closed interval {@code [0, MAX_STARS]}.
 * A value of {@code 0} denotes “not selected”.
 */
public class CharacteristicRating {
    private static final int maxStars = 3;

    private final String characteristicId;
    private final int stars;

    public CharacteristicRating(String characteristicId, int stars) {
        this.characteristicId = characteristicId;
        this.stars = clampToRange(stars, 0, maxStars);
    }


    // ---------- Getter & Setter ----------
    public String getCharacteristicRatingId() { return characteristicId; }
    public int getCharacteristicStars() { return stars; }
}
