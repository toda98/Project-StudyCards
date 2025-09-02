package de.uniol.studycards.gamelogic.domain.resource;

import static de.uniol.studycards.gamelogic.common.Clamp.clampToRange;

/**
 * Bounded integer resource; {@code current} is always kept within {@code [0, max]}.
 */
public abstract class Resource {
    private int max;
    private int current;

    /**
     * Creates a resource with an immutable upper bound.
     * The initial {@code current} value is clamped to {@code [0, max]}.
     *
     * @param max     inclusive upper bound (must be >= 0)
     * @param current initial value; clamped to {@code [0, max]}
     * @throws IllegalArgumentException if {@code max < 0}
     */
    protected Resource(int max, int current) {
        if (max < 0) throw new IllegalArgumentException("max < 0");
        this.max = max;
        this.current = clampToRange(current, 0, max);
    }

    public void setCurrent(int current) {
        this.current = clampToRange(current, 0, max);
    }

    protected void setMaxClamped(int newMax) {
        int nm = Math.max(0, newMax);
        this.max = nm;
        if (this.current > nm) this.current = nm;
    }

    public void increaseBy(int value) {
        this.current = clampToRange(this.current + value, 0, max);
    }

    // Getter & Setter Methods
    public int getMax() { return max; }
    public int getCurrent() { return current; }
}
