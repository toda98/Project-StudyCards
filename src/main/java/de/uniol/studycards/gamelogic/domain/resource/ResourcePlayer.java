package de.uniol.studycards.gamelogic.domain.resource;

/**
 * Player-bound typed resource wrapping {@link Resource} with a {@link ResourceType}.
 * Clamping to {@code [0, max]} is handled by the base class.
 */
public class ResourcePlayer extends Resource {
    private final ResourceType resourceType;

    /**
     * Creates a player resource with a fixed {@code resourceType}.
     *
     * @param resourceType kind of resource (e.g., ENERGY, STRESS)
     * @param maxValue     inclusive upper bound (>= 0)
     * @param current      initial value; clamped by {@link Resource}
     */
    public ResourcePlayer(ResourceType resourceType, int maxValue, int current) {
        super(maxValue, current);
        this.resourceType = resourceType;
    }

    // Getter & Setter
    public ResourceType getResourceType() {
        return resourceType;
    }

}
