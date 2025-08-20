package de.uniol.studycards.gamelogic.domain.module;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FieldOfStudyTest {

    @Test
    void toString_printsIdDashName() {
        FieldOfStudy fos = new FieldOfStudy("CS_BSC", "Informatik B.Sc.");
        assertEquals("CS_BSC – Informatik B.Sc.", fos.toString());
    }
}
