package de.uniol.studycards.datastorage;

import de.uniol.studycards.datastorage.storage.CardStorage;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class DataRepository {
    private final DatabaseManager db;
    private final CardStorage cardStorage;

    public DataRepository(DatabaseManager db) {
        this.db = db;
        this.cardStorage = new CardStorage();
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
}
