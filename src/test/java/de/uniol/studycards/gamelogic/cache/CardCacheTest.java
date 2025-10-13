package de.uniol.studycards.gamelogic.cache;

import de.uniol.studycards.datastorage.DataRepository;
import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CardCacheTest {

    private static CardCache<PlayerCard> cache;

    @BeforeAll
    static void setup() throws Exception {
        DatabaseManager dbm = new DatabaseManager("E:/JavaProjects/studycards.db");
        DataRepository repo = new DataRepository(dbm);
        List<PlayerCard> all = repo.loadAllPlayerCards();
        cache = new CardCache<>(all);
    }

    @Test
    void getAllPlayerCards_returnsData() {
        List<PlayerCard> all = cache.getAllCards();
        assertFalse(all.isEmpty(), "Alle Karten sollten geladen sein");
    }

    @Test
    void getPlayerCardsByPhase_includesBothAndCorrectPhase() {
        List<PlayerCard> lecture = cache.getCardsByPhase(CardPhaseType.LECTURE);
        assertFalse(lecture.isEmpty(), "Es sollte Karten für die Vorlesungsphase geben");

        // Prüfen: jede Karte muss entweder LECTURE oder BOTH enthalten
        boolean allValid = lecture.stream().allMatch(pc ->
                List.of(pc.getCardPhaseType()).contains(CardPhaseType.LECTURE));
        assertTrue(allValid, "Nur Karten mit Phase LECTURE oder BOTH sollten enthalten sein");
    }

    @Test
    void noDuplicatesPerPhase() {
        List<PlayerCard> lecture = cache.getCardsByPhase(CardPhaseType.LECTURE);
        long distinctCount = lecture.stream().map(PlayerCard::getCardId).distinct().count();
        assertEquals(distinctCount, lecture.size(), "Keine Duplikate pro Phase erlaubt");
    }
}
