package de.uniol.studycards.gui.dto;

public record UiCard(
        String cardId,
        String name,
        int energyCost,
        int previewDeltaEnergy,
        int previewDeltaStress,
        int previewDeltaLearn
) {}

