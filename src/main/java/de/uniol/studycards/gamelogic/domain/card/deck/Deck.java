package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;

public class Deck {
    private final Deque<PlayerCard> cards;   // Kartenstapel
    private final int handSize;
    private final Random rng;

    public Deck(List<PlayerCard> cards, int handSize, long seed) {
        this.cards = new ArrayDeque<>(cards);
        this.handSize = handSize;
        this.rng = new Random(seed);
    }

    public PlayerCard drawCard() {
        return cards.pollFirst(); // null wenn leer
    }

    public List<PlayerCard> drawCards(int n) {
        List<PlayerCard> drawn = new ArrayList<>();
        for (int i = 0; i < n && !cards.isEmpty(); i++) {
            drawn.add(drawCard());
        }
        return drawn;
    }

    public List<PlayerCard> drawHand() {
        return drawCards(handSize);
    }

    public void reshuffle(List<PlayerCard> toShuffleBack) {
        List<PlayerCard> temp = new ArrayList<>(cards);
        temp.addAll(toShuffleBack);
        Collections.shuffle(temp, rng);
        cards.clear();
        cards.addAll(temp);
    }

    public int size() {
        return cards.size();
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    // Getter & Setter
    public int getHandSize() {
        return handSize;
    }
}
