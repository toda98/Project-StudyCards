package de.uniol.studycards.gamelogic.domain.characteristic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class CharacteristicRatingTest {

    @ParameterizedTest(name = "stars={0} -> expected={1}")
    @CsvSource({
            "-5, 0",   // stark unterhalb -> clamp auf 0
            "-1, 0",   // unterhalb -> clamp auf 0
            "0, 0",    // Randwert unten
            "1, 1",    // innerhalb
            "2, 2",    // innerhalb
            "3, 3",    // Randwert oben (MAX)
            "4, 3",    // oberhalb -> clamp auf 3
            "99, 3"    // stark oberhalb -> clamp auf 3
    })
    @DisplayName("Stars werden korrekt auf [0,3] geklemmt")
    void starsAreClampedToRange(int input, int expected) {
        CharacteristicRating r = new CharacteristicRating("CTR_TECH", input);
        assertEquals(expected, r.getCharacteristicStars());
    }

    @Test
    @DisplayName("Characteristic-ID wird unverändert gespeichert")
    void characteristicIdIsStored() {
        String id = "CTR_COMMITMENT";
        CharacteristicRating r = new CharacteristicRating(id, 2);
        assertEquals(id, r.getCharacteristicRatingId());
    }

    @Test
    @DisplayName("Null als Characteristic-ID ist erlaubt (keine Validierung im Modell)")
    void nullIdIsAccepted() {
        assertDoesNotThrow(() -> {
            CharacteristicRating r = new CharacteristicRating(null, 1);
            assertNull(r.getCharacteristicRatingId());
            assertEquals(1, r.getCharacteristicStars());
        });
    }

    @Test
    @DisplayName("Semantik: 0 Sterne entspricht 'nicht gewählt'")
    void zeroStarsMeansNotSelected() {
        CharacteristicRating r = new CharacteristicRating("CTR_ANY", 0);
        assertEquals(0, r.getCharacteristicStars());
        // Weitere Logik (z. B. Interpretation von 0) wird an anderer Stelle geprüft.
    }
}
