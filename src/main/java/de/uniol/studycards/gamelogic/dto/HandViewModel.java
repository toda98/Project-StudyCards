package de.uniol.studycards.gamelogic.dto;

import java.util.List;

public record HandViewModel(
        List<UiCard> hand,
        int energyCurrent,
        int energyMax,
        int stressCurrent,
        int stressMax
) {}