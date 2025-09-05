package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.datastorage.DatabaseManager;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CardStorageTest {
    private static DatabaseManager dbm;
    private static CardStorage storage;

    @BeforeAll
    static void setup() {
        dbm = new DatabaseManager("E:/JavaProjects/studycards.db");
        storage = new CardStorage();
    }

    @Test
    void loadPlayerCardsBasic_returnsData() throws Exception {
        try (Connection con = dbm.getConnection()) {
            List<PlayerCard> cards = storage.loadPlayerCardsBasic(con);
            assertFalse(cards.isEmpty(), "Es sollten Spielerkarten geladen werden");
            PlayerCard first = cards.get(0);
            assertNotNull(first.getCardId());
            assertNotNull(first.getCardName());
            assertTrue(first.getCardPhaseType().length > 0);
        }
    }

    @Test
    void loadAndAttachEffects_attachesEffectsPlayer() throws Exception {
        try (Connection con = dbm.getConnection()) {
            List<PlayerCard> cards = storage.loadPlayerCardsBasic(con);
            storage.loadAndAttachEffectsPlayer(con, cards);

            boolean foundWithEffects = cards.stream().anyMatch(c -> c.getCardEffect() != null && c.getCardEffect().length > 0);
            assertTrue(foundWithEffects, "Mindestens eine Karte sollte Effekte besitzen");
        }
    }
}
