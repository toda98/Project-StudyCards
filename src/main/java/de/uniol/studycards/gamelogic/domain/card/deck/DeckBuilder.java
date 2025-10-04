package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.Card;

import java.util.*;


/**
 * Builder for {@link Deck} instances from a given card pool.
 * <p>
 * Uses a deterministic {@link Random} seeded via the constructor to shuffle the
 * resulting deck.
 * </p>
 */
public final class DeckBuilder<T extends Card> {
    private final List<T> pool;
    private final Random rng;
    private int limit = Integer.MAX_VALUE;
    private int handSize = 6;
    private boolean allowDuplicates = true;

    public DeckBuilder(List<T> base, long seed) {
        this.pool = new ArrayList<>(base);
        this.rng = new Random(seed);
    }

    public DeckBuilder<T> apply(GameParameters p) {
        this.handSize = p.getPlayerMaxHandCards();
        this.limit = p.getDeckPlayerSize();
        return this;
    }

    public DeckBuilder<T> limit(int n) {
        this.limit = n;
        return this;
    }

    public DeckBuilder<T> handSize(int n) {
        this.handSize = n;
        return this;
    }

    public DeckBuilder<T> allowDuplicates(boolean allow) {
        this.allowDuplicates = allow;
        return this;
    }

    public Deck<T> buildShuffled() {
        List<T> cards = new ArrayList<>(pool);

        if (cards.size() > limit) {
            cards = cards.subList(0, limit);
        }

        if (!allowDuplicates) {
            Set<String> seen = new HashSet<>();
            cards.removeIf(c -> !seen.add(c.getCardId()));
        }

        Collections.shuffle(cards, rng);
        return new Deck<>(cards, handSize, rng.nextLong());
    }
}

