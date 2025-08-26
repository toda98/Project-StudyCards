package de.uniol.studycards.gamelogic.domain.resource;

/**
 * Typed resource that binds a {@link ResourceType} to the bounded {@link Resource}.
 * Clamping of {@code current} to {@code [0, max]} is handled by the base class.
 */
public class ResourceAssessment extends Resource {
    private final ResourceType resourceType;

    /**
     * Creates a typed resource with an immutable {@code resourceType}.
     *
     * @param resourceType the resource kind (e.g., ENERGY, STRESS)
     * @param maxValue     inclusive upper bound (>= 0)
     * @param current      initial value; clamped by {@link Resource}
     */
    public ResourceAssessment(ResourceType resourceType, int maxValue, int current) {
        super(maxValue, current);
        this.resourceType = resourceType;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }
}
