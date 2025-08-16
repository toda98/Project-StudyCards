package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;

public final class DeckBuilder {
    private final List<PlayerCard> pool;
    private final Random rng;
    private int limit = Integer.MAX_VALUE;
    private int handSize = 5;
    private boolean allowDuplicates = true;

    public DeckBuilder(List<PlayerCard> base, long seed) {
        this.pool = new ArrayList<>(base);
        this.rng = new Random(seed);
    }

    public DeckBuilder limit(int n) {
        this.limit = n;
        return this;
    }

    public DeckBuilder handSize(int n) {
        this.handSize = n;
        return this;
    }

    public DeckBuilder allowDuplicates(boolean allow) {
        this.allowDuplicates = allow;
        return this;
    }

    public Deck buildShuffled() {
        List<PlayerCard> cards = new ArrayList<>(pool);

        if (cards.size() > limit) {
            cards = cards.subList(0, limit);
        }

        if (!allowDuplicates) {
            Set<String> seen = new HashSet<>();
            cards.removeIf(c -> !seen.add(c.getCardId()));
        }

        Collections.shuffle(cards, rng);
        return new Deck(cards, handSize, rng.nextLong());
    }
}

