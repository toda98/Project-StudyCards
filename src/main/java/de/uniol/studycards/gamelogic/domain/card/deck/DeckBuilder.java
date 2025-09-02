package de.uniol.studycards.gamelogic.domain.card.deck;

import de.uniol.studycards.gamelogic.common.GameParameters;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;


/**
 * Builder for {@link Deck} instances from a given card pool.
 * <p>
 * Uses a deterministic {@link Random} seeded via the constructor to shuffle the
 * resulting deck.
 * </p>
 */
public final class DeckBuilder {
    private final List<PlayerCard> pool;
    private final Random rng;
    private int limit = Integer.MAX_VALUE;
    private int handSize = 6;
    private boolean allowDuplicates = true;

    /**
     * Initializes the builder with a copy of the base pool.
     *
     * @param base cards to build from (copied defensively)
     * @param seed RNG seed used for shuffling and for the deck's internal RNG
     */
    public DeckBuilder(List<PlayerCard> base, long seed) {
        this.pool = new ArrayList<>(base);
        this.rng = new Random(seed);
    }

    public DeckBuilder apply(GameParameters p) {
        this.handSize = p.getPlayerMaxHandCards();
        this.limit = p.getDeckPlayerSize();
        return this;
    }

    /** Sets the maximum number of cards to include in the deck (default: unlimited). */
    public DeckBuilder limit(int n) {
        this.limit = n;
        return this;
    }

    /** Sets the hand size used by {@link Deck#drawHand()} (default: 6). */
    public DeckBuilder handSize(int n) {
        this.handSize = n;
        return this;
    }

    /**
     * Controls whether duplicate cards (by id) are allowed in the deck (default: true).
     * When {@code false}, only the first occurrence of a {@code cardId} is kept.
     */
    public DeckBuilder allowDuplicates(boolean allow) {
        this.allowDuplicates = allow;
        return this;
    }

    /**
     * Builds a shuffled deck:
     * <ol>
     *   <li>copies the pool,</li>
     *   <li>truncates to {@code limit} if needed,</li>
     *   <li>optionally removes duplicates by {@code cardId},</li>
     *   <li>shuffles using the builder's RNG,</li>
     *   <li>creates a {@link Deck} with a derived RNG seed.</li>
     * </ol>
     */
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

