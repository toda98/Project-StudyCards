package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    private PlayerCard dummyCard(String id) {
        PlayerCard c = new PlayerCard();
        c.setCardId(id);
        c.setCardName("Card " + id);
        return c;
    }

    @Test
    void testDrawCardReducesSize() {
        List<PlayerCard> pool = List.of(dummyCard("c1"), dummyCard("c2"));
        Deck<PlayerCard> deck = new Deck<>(pool, 1, 42L);

        PlayerCard drawn = deck.drawCard();
        assertNotNull(drawn, "Es sollte eine Karte gezogen werden");
        assertEquals(1, deck.size(), "Deck sollte um 1 reduziert sein");
    }

    @Test
    void testDrawHandReturnsCorrectSize() {
        List<PlayerCard> pool = List.of(dummyCard("c1"), dummyCard("c2"), dummyCard("c3"));
        Deck<PlayerCard> deck = new Deck<>(pool, 2, 42L);

        List<PlayerCard> hand = deck.drawHand();
        assertEquals(2, hand.size(), "Hand sollte 2 Karten enthalten");
    }
}
