package de.uniol.studycards.gamelogic.domain.resource;

public class ResourcePlayer extends Resource {
    private final ResourceType resourceType;

    // For Player Ressource
    public ResourcePlayer(ResourceType resourceType, int maxValue, int current) {
        super(maxValue, current);
        this.resourceType = resourceType;
    }

    // Getter & Setter
    public ResourceType getResourceType() {
        return resourceType;
    }

}
