package de.uniol.studycards.gamelogic.cache;

import de.uniol.studycards.gamelogic.domain.card.Card;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Read-only in-memory cache of card items.
 * Returns unmodifiable views where appropriate.
 */
public class CardCache<T extends Card> {
    private final List<T> allCards;

    /**
     * Initializes the cache with a preloaded list of player cards.
     * The list reference is kept as-is; callers should not mutate it afterward.
     */
    public CardCache(List<T> allCards) {
        this.allCards = (allCards == null) ? List.of() : List.copyOf(allCards);
    }

    /** All cached cards (unmodifiable). */
    public List<T> getAllCards() {
        return Collections.unmodifiableList(allCards);
    }

    public List<T> getCardsByPhase(CardPhaseType phase) {
        if (phase == null) return List.of();
        return allCards.stream()
                .filter(c -> {
                    CardPhaseType[] phases = c.getCardPhaseType();
                    return phases != null && Arrays.asList(phases).contains(phase);
                })
                .collect(Collectors.toList());
    }
}
