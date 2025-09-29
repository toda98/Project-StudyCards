package de.uniol.studycards.gui.dto;

import java.util.List;

public class SelectedCardsSummaryDTO {
    private final List<CardDTO> selectedCards;
    private final List<EffectLineDTO> aggregatedEffects;

    public SelectedCardsSummaryDTO(List<CardDTO> selectedCards,
                                   List<EffectLineDTO> aggregatedEffects) {
        this.selectedCards = selectedCards;
        this.aggregatedEffects = aggregatedEffects;
    }

    public List<CardDTO> getSelectedCards() { return selectedCards; }
    public List<EffectLineDTO> getAggregatedEffects() { return aggregatedEffects; }
}
