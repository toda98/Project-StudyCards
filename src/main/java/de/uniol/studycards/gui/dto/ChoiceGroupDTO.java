package de.uniol.studycards.gui.dto;

import java.util.List;

public class ChoiceGroupDTO {
    private final String label;                // z. B. "Zufall"
    private final List<ChoiceOptionDTO> options;

    public ChoiceGroupDTO(String label, List<ChoiceOptionDTO> options) {
        this.label = (label == null || label.isBlank()) ? "Zufall" : label;
        this.options = (options == null) ? List.of() : List.copyOf(options);
    }


    // ---------- Getter & Setter ----------
    public String getLabel() { return label; }
    public List<ChoiceOptionDTO> getOptions() { return options; }
}
