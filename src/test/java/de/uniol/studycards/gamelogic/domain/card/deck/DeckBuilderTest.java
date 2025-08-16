package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeckBuilderTest {

    private PlayerCard dummyCard(String id) {
        PlayerCard c = new PlayerCard();
        c.setCardId(id);
        c.setCardName("Card " + id);
        return c;
    }


    @Test
    void testNoDuplicatesIfDisabled() {
        List<PlayerCard> pool = List.of(
                dummyCard("c1"), dummyCard("c1"), dummyCard("c2")
        );

        Deck deck = new DeckBuilder(pool, 42L)
                .allowDuplicates(false)
                .buildShuffled();

        assertEquals(2, deck.size(), "Deck sollte keine Duplikate enthalten");
    }

    @Test
    void testHandSizeConfiguration() {
        List<PlayerCard> pool = List.of(
                dummyCard("c1"), dummyCard("c2"), dummyCard("c3")
        );

        Deck deck = new DeckBuilder(pool, 42L)
                .handSize(2)
                .buildShuffled();

        List<PlayerCard> hand = deck.drawHand();
        assertEquals(2, hand.size(), "Hand sollte genau 2 Karten enthalten");
    }
}
