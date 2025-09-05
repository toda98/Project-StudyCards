package de.uniol.studycards.gamelogic.dto;

public record UiCard(
        String cardId,
        String name,
        int energyCost,
        int previewDeltaEnergy,
        int previewDeltaStress,
        int previewDeltaLearn
) {}

