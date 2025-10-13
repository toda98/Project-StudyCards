package de.uniol.studycards.gui.dto.enums;

public enum ResourceTypeDTO {
    ENERGY("Energie"),
    LEARN_PROGRESS("Lernfortschritt"),
    STRESS("Stress"),
    ENERGY_COST("Energiekosten"),
    UNKNOWN("-");

    private final String label;

    ResourceTypeDTO(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
