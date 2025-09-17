package de.uniol.studycards.gamelogic.domain.card;

import de.uniol.studycards.gamelogic.domain.effect.Effect;

public class SpecialEventCard extends Card {
    private int activeRounds;
    private boolean isActive;
    private Effect[] cardEffect;
}
