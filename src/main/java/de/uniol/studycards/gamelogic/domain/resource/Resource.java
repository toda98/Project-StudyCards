package de.uniol.studycards.gamelogic.domain.resource;

public abstract class Resource {
    private final int max;
    private int current;

    protected Resource(int max, int current) {
        if (max < 0) throw new IllegalArgumentException("max < 0");
        this.max = max;
        this.current = current;
    }

    public void setCurrent(int current) {
        this.current = setLimit(current);
    }

    public void increaseBy(int value) {
        this.current = setLimit(this.current + value);
    }

    private int setLimit(int value) {
        if (value < 0) return 0;
        if (value > max) return max;
        return value;
    }

    // Getter & Setter Methods
    public int getMax() { return max; }
    public int getCurrent() { return current; }
}
