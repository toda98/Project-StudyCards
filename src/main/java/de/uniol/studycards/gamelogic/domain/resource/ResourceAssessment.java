package de.uniol.studycards.gamelogic.domain.resource;

public class ResourceAssessment extends Resource {
    private final ResourceType resourceType;

    public ResourceAssessment(ResourceType resourceType, int maxValue, int current) {
        super(maxValue, current);
        this.resourceType = resourceType;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }
}
