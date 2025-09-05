package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.common.GameParametersTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeckBuilderTest {

    private PlayerCard dummyCard(String id) {
        PlayerCard c = new PlayerCard();
        c.setCardId(id);
        c.setCardName("Card " + id);
        return c;
    }

    private List<PlayerCard> makePool(int n) {
        List<PlayerCard> list = new ArrayList<>(n);
        for (int i = 1; i <= n; i++) list.add(dummyCard("c" + i));
        return list;
    }

    @Test
    void testNoDuplicatesIfDisabled() {
        List<PlayerCard> pool = List.of(
                dummyCard("c1"), dummyCard("c1"), dummyCard("c2")
        );

        Deck<PlayerCard> deck = new DeckBuilder(pool, 42L)
                .allowDuplicates(false)
                .buildShuffled();

        assertEquals(2, deck.size(), "Deck sollte keine Duplikate enthalten");
    }

    @Test
    void testHandSizeAndDeckSizeFromGameParameters() {
        GameParameters params = GameParametersTest.createForDeck(30, 6);
        List<PlayerCard> pool = makePool(50); // Pool größer als Limit

        Deck deck = new DeckBuilder(pool, 42L)
                .apply(params)            // setzt handSize & limit aus params
                .allowDuplicates(true)
                .buildShuffled();

        assertEquals(30, deck.size(), "Deckgröße sollte dem deck_player_size aus Params entsprechen");
        assertEquals(6, deck.getHandSize(), "Handgröße sollte dem player_max_hand_cards aus Params entsprechen");

        List<PlayerCard> hand = deck.drawHand();
        assertEquals(6, hand.size(), "Gezogene Hand sollte Handgröße aus Params haben");
    }

    @Test
    void testDeckSizeIsPoolBoundIfPoolSmallerThanLimit() {
        GameParameters params = GameParametersTest.createForDeck(30, 6);
        List<PlayerCard> pool = makePool(26); // Pool kleiner als Limit

        Deck deck = new DeckBuilder(pool, 42L)
                .apply(params)
                .allowDuplicates(true)
                .buildShuffled();

        assertEquals(26, deck.size(), "Wenn der Pool kleiner als deck_player_size ist, ist die Deckgröße = Poolgröße (ohne künstliches Auffüllen).");
    }
}