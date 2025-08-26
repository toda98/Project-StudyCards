package de.uniol.studycards.gamelogic.domain.characteristic;

import static de.uniol.studycards.gamelogic.common.Clamp.clampToRange;

/**
 * Immutable value object representing a star rating for a characteristic.
 * Stars are clamped to the closed interval {@code [0, MAX_STARS]}.
 * A value of {@code 0} denotes “not selected”.
 */
public class CharacteristicRating {
    private static final int maxStars = 3;

    private final String characteristicId;
    private final int stars;

    /**
     * Creates a rating for the given characteristic.
     * The {@code stars} value is clamped to {@code [0, MAX_STARS]}.
     *
     * @param characteristicId the characteristic identifier
     * @param stars            raw star value; will be clamped
     */
    public CharacteristicRating(String characteristicId, int stars) {
        this.characteristicId = characteristicId;
        this.stars = clampToRange(stars, 0, maxStars);
    }



    // Getter & Setter
    public String getCharacteristicRatingId() { return characteristicId; }
    public int getCharacteristicStars() { return stars; }
}
