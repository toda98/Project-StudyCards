package de.uniol.studycards.gamelogic.common;

/**
 * Utility class for clamping numeric values.
 * This class is non-instantiable.
 */
public final class Clamp {
    private Clamp() {}

    /**
     * Clamps {@code value} to the closed interval {@code [min, max]} (inclusive).
     *
     * @param value the value to clamp
     * @param min   the inclusive lower bound
     * @param max   the inclusive upper bound
     * @return a value within {@code [min, max]}
     * @throws IllegalArgumentException if {@code min > max}
     */
    public static int clampToRange(int value, int min, int max) {
        if (min > max) throw new IllegalArgumentException("Clamp failed: min ("+min+") > max ("+max+")");
        return Math.max(min, Math.min(value, max));
    }
}
