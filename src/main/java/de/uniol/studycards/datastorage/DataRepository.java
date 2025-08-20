package de.uniol.studycards.datastorage;

import de.uniol.studycards.datastorage.storage.CardStorage;
import de.uniol.studycards.datastorage.storage.FieldOfStudyStorage;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.module.FieldOfStudy;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class DataRepository {
    private final DatabaseManager db;
    private final CardStorage cardStorage;
    private final FieldOfStudyStorage fieldOfStudyStorage;

    public DataRepository(DatabaseManager db) {
        this.db = db;
        this.cardStorage = new CardStorage();
        this.fieldOfStudyStorage = new FieldOfStudyStorage();
    }

    public List<PlayerCard> loadAllPlayerCards() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<PlayerCard> playerCards = cardStorage.loadPlayerCardsBasic(dbConnection);
            cardStorage.loadAndAttachEffects(dbConnection, playerCards);
            cardStorage.loadAndAttachChoiceGroups(dbConnection, playerCards);
            dbConnection.commit();
            return playerCards;
        }
    }

    public List<FieldOfStudy> loadAllFieldOfStudy() throws SQLException {
        try (Connection dbConnection = db.getConnection()) {
            List<FieldOfStudy> list = fieldOfStudyStorage.loadFieldOfStudy(dbConnection);
            dbConnection.commit();
            return list;
        }
    }
}
