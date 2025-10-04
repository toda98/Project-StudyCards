package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.Card;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;

/**
 * FIFO deck of {@link PlayerCard}s backed by a deque.
 * <p>Not thread-safe. Randomization is deterministic given the seed.</p>
 */
public class Deck<T extends Card> {
    private final Deque<T> cards;   // Kartenstapel
    private final int handSize;
    private final Random rng;

    public Deck(List<T> cards, int handSize, long seed) {
        this.cards = new ArrayDeque<>(cards);
        this.handSize = handSize;
        this.rng = new Random(seed);
    }

    public T drawCard() {
        return cards.pollFirst(); // null wenn leer
    }

    public List<T> drawCards(int n) {
        List<T> drawn = new ArrayList<>();
        for (int i = 0; i < n && !cards.isEmpty(); i++) {
            drawn.add(drawCard());
        }
        return drawn;
    }

    public List<T> drawHand() {
        return drawCards(handSize);
    }

    public void reshuffle(List<T> toShuffleBack) {
        List<T> temp = new ArrayList<>(cards);
        temp.addAll(toShuffleBack);
        Collections.shuffle(temp, rng);
        cards.clear();
        cards.addAll(temp);
    }

    public int size() {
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
