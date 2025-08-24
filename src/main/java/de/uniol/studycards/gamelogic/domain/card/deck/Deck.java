package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;

/**
 * FIFO deck of {@link PlayerCard}s backed by a deque.
 * <p>Not thread-safe. Randomization is deterministic given the seed.</p>
 */
public class Deck {
    private final Deque<PlayerCard> cards;   // Kartenstapel
    private final int handSize;
    private final Random rng;

    /**
     * Creates a deck from the given card order.
     * The list is not shuffled here; callers may pass a pre-shuffled list.
     *
     * @param cards    initial card order (top-to-bottom)
     * @param handSize number of cards drawn by {@link #drawHand()}
     * @param seed     RNG seed used for {@link #reshuffle(List)}
     */
    public Deck(List<PlayerCard> cards, int handSize, long seed) {
        this.cards = new ArrayDeque<>(cards);
        this.handSize = handSize;
        this.rng = new Random(seed);
    }

    /**
     * Draws the top card or returns {@code null} if the deck is empty.
     */
    public PlayerCard drawCard() {
        return cards.pollFirst(); // null wenn leer
    }

    /**
     * Draws up to {@code n} cards (fewer if the deck runs out).
     */
    public List<PlayerCard> drawCards(int n) {
        List<PlayerCard> drawn = new ArrayList<>();
        for (int i = 0; i < n && !cards.isEmpty(); i++) {
            drawn.add(drawCard());
        }
        return drawn;
    }

    /**
     * Draws a hand with the configured {@code handSize}.
     */
    public List<PlayerCard> drawHand() {
        return drawCards(handSize);
    }

    /**
     * Returns the given cards to the deck, then shuffles all remaining cards using the internal RNG.
     * The resulting order is deterministic for the same seed and inputs.
     */
    public void reshuffle(List<PlayerCard> toShuffleBack) {
        List<PlayerCard> temp = new ArrayList<>(cards);
        temp.addAll(toShuffleBack);
        Collections.shuffle(temp, rng);
        cards.clear();
        cards.addAll(temp);
    }


    public int deckSize() {
        return cards.size();
    }

    public boolean deckIsEmpty() {
        return cards.isEmpty();
    }

    // Getter & Setter
    public int getHandSize() {
        return handSize;
    }
}
