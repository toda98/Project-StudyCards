package de.uniol.studycards.gamelogic.cache;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Read-only in-memory cache of {@link PlayerCard} items.
 * Returns unmodifiable views where appropriate. Not thread-safe.
 */
public class CardCache {
    private final List<PlayerCard> allPlayerCards;

    /**
     * Initializes the cache with a preloaded list of player cards.
     * The list reference is kept as-is; callers should not mutate it afterwards.
     */
    public CardCache(List<PlayerCard> allPlayerCards) {
        this.allPlayerCards = allPlayerCards;
    }

    /** Returns an unmodifiable view of all cached player cards. */
    public List<PlayerCard> getAllPlayerCards() {
        return Collections.unmodifiableList(allPlayerCards);
    }

    /**
     * Returns all cards that are available in the given phase.
     * A card matches if its {@code CardPhaseType[]} contains the requested phase.
     */
    public List<PlayerCard> getByPhase(CardPhaseType phase) {
        return allPlayerCards.stream()
                .filter(pc -> Arrays.asList(pc.getCardPhaseType()).contains(phase))
                .collect(Collectors.toList());
    }
}
