package de.uniol.studycards.gui.dto;

import de.uniol.studycards.gui.dto.enums.OperatorTypeDTO;
import de.uniol.studycards.gui.dto.enums.ResourceTypeDTO;

public class CardEffectLineDTO {
    private final ResourceTypeDTO resourceType;
    private final OperatorTypeDTO operator;
    private final int value;

    public CardEffectLineDTO(ResourceTypeDTO resourceType, OperatorTypeDTO operator, int value) {
        this.resourceType = resourceType;
        this.operator = operator;
        this.value = value;
    }

    @Override
    public String toString() {
        String opSymbol = switch (operator) {
            case ADDITION -> "+";
            case SUBTRACTION -> "-";
            case MULTIPLICATION -> "×";
            case DIVISION -> "÷";
            default -> "";
        };
        return opSymbol + value + " " + resourceType.getLabel();
    }


    // ---------- Getter & Setter ----------
    public ResourceTypeDTO getResourceType() { return resourceType; }
    public OperatorTypeDTO getOperator() { return operator; }
    public int getValue() { return value; }
}
