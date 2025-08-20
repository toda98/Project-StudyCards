package de.uniol.studycards.gamelogic.cache;

import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.util.*;
import java.util.stream.Collectors;

public class CardCache {
    private final List<PlayerCard> allPlayerCards;

    public CardCache(List<PlayerCard> allPlayerCards) {
        this.allPlayerCards = allPlayerCards;
    }

    public List<PlayerCard> getAllPlayerCards() {
        return Collections.unmodifiableList(allPlayerCards);
    }

    public List<PlayerCard> getByPhase(CardPhaseType phase) {
        return allPlayerCards.stream()
                .filter(pc -> Arrays.asList(pc.getCardPhaseType()).contains(phase))
                .collect(Collectors.toList());
    }
}
