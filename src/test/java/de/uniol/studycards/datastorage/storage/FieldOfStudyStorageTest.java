package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FieldOfStudyStorageTest {
    private static final String JDBC_URL = "jdbc:sqlite:file:test_fos?mode=memory&cache=shared";
    private Connection conn;

    @BeforeEach
    void setup() throws Exception {
        conn = DriverManager.getConnection(JDBC_URL);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("""
                CREATE TABLE IF NOT EXISTS field_of_study (
                    field_of_study_id TEXT PRIMARY KEY,
                    name TEXT NOT NULL
                )
            """);
            st.execute("DELETE FROM field_of_study");
            st.execute("""
                INSERT INTO field_of_study(field_of_study_id, name) VALUES
                ('CS_BSC','Informatik B.Sc.'),
                ('MATH_BSC','Mathematik B.Sc.'),
                ('PHYS_BSC','Physik B.Sc.')
            """);
        }
        conn.setAutoCommit(true);
    }

    @AfterEach
    void teardown() throws Exception {
        if (conn != null) conn.close();
    }

    @Test
    void loadFieldOfStudyAsList_returnsOrderedByName() throws Exception {
        FieldOfStudyStorage storage = new FieldOfStudyStorage();
        try (Connection c = DriverManager.getConnection(JDBC_URL)) {
            List<FieldOfStudy> list = storage.loadFieldOfStudy(c);

            assertEquals(3, list.size());
            assertEquals("Informatik B.Sc.", list.get(0).getFieldOfStudyName());
            assertEquals("Mathematik B.Sc.", list.get(1).getFieldOfStudyName());
            assertEquals("Physik B.Sc.", list.get(2).getFieldOfStudyName());
            assertEquals("CS_BSC", list.get(0).getFieldOfStudyId());
        }
    }
}
