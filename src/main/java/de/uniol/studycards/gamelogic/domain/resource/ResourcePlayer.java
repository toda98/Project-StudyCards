package de.uniol.studycards.gamelogic.domain.resource;

/**
 * Player-bound typed resource wrapping {@link Resource} with a {@link ResourceType}.
 * Clamping to {@code [0, max]} is handled by the base class.
 */
public class ResourcePlayer extends Resource {
    private final ResourceType resourceType;

    public ResourcePlayer(ResourceType resourceType, int maxValue, int current) {
        super(maxValue, current);
        this.resourceType = resourceType;
    }

    public void addToMax(int delta) {
        if (delta == 0) return;
        int newMax = Math.max(0, getMax() + delta);
        setMaxClamped(newMax);
    }


    // ---------- Getter & Setter ----------
    public ResourceType getResourceType() {
        return resourceType;
    }

}
