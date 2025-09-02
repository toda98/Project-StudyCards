package de.uniol.studycards.gamelogic.domain.resource;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourceTest {

    /** Minimal-Implementierung für Tests */
    static class TestResource extends Resource {
        TestResource(int max, int current) {
            super(max, current);
        }
    }

    @Test
    @DisplayName("Konstruktor: Initialwert wird korrekt geklemmt")
    void constructorClampsCurrent() {
        Resource r1 = new TestResource(10, 5);
        assertEquals(5, r1.getCurrent());

        Resource r2 = new TestResource(10, -5);
        assertEquals(0, r2.getCurrent());

        Resource r3 = new TestResource(10, 99);
        assertEquals(10, r3.getCurrent());
    }

    @Test
    @DisplayName("Konstruktor: max < 0 wirft IllegalArgumentException")
    void constructorWithNegativeMaxThrows() {
        assertThrows(IllegalArgumentException.class, () -> new TestResource(-1, 0));
    }

    @Test
    @DisplayName("setCurrent: klemmt Wert in [0,max]")
    void setCurrentClamps() {
        Resource r = new TestResource(10, 0);
        r.setCurrent(7);
        assertEquals(7, r.getCurrent());

        r.setCurrent(-10);
        assertEquals(0, r.getCurrent());

        r.setCurrent(50);
        assertEquals(10, r.getCurrent());
    }

    @Test
    @DisplayName("increaseBy: addiert Wert und klemmt in [0,max]")
    void increaseByClamps() {
        Resource r = new TestResource(10, 5);
        r.increaseBy(3);
        assertEquals(8, r.getCurrent());

        r.increaseBy(-20);
        assertEquals(0, r.getCurrent());

        r.increaseBy(50);
        assertEquals(10, r.getCurrent());
    }

    @Test
    @DisplayName("Getter: gibt Max korrekt zurück")
    void getterMax() {
        Resource r = new TestResource(42, 0);
        assertEquals(42, r.getMax());
    }
}
