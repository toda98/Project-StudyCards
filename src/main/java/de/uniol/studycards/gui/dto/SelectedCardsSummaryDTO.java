package de.uniol.studycards.gui.dto;

import java.util.List;

public class SelectedCardsSummaryDTO {
    private final List<CardDTO> selectedCards;
    private final List<CardEffectLineDTO> aggregatedEffects;

    public SelectedCardsSummaryDTO(List<CardDTO> selectedCards,
                                   List<CardEffectLineDTO> aggregatedEffects) {
        this.selectedCards = selectedCards;
        this.aggregatedEffects = aggregatedEffects;
    }


    // ---------- Getter & Setter ----------
    public List<CardDTO> getSelectedCards() { return selectedCards; }
    public List<CardEffectLineDTO> getAggregatedEffects() { return aggregatedEffects; }
}
