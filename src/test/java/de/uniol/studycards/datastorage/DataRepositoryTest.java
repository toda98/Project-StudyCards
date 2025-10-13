package de.uniol.studycards.datastorage;

import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataRepositoryTest {

    private static DataRepository repo;

    @BeforeAll
    static void setup() {
        DatabaseManager dbm = new DatabaseManager("E:/JavaProjects/studycards.db");
        repo = new DataRepository(dbm);
    }

    @Test
    void loadAllPlayerCards_returnsConsistentData() throws Exception {
        List<PlayerCard> all1 = repo.loadAllPlayerCards();
        List<PlayerCard> all2 = repo.loadAllPlayerCards();

        assertFalse(all1.isEmpty(), "Die Liste darf nicht leer sein");
        assertEquals(all1.size(), all2.size(), "Mehrfaches Laden sollte konsistente Ergebnisse liefern");
    }
}
