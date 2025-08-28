package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.common.GameParameters;

import java.sql.*;
import java.util.*;

/**
 * Provides database access for loading global game parameters.
 *
 * <p>The {@code GameParametersStorage} reads configuration values
 * (such as player energy, stress limits, deck sizes, spawn probabilities, etc.)
 * from the {@code game_default_parameters} table. These parameters
 * control the balancing and default behavior of the game.</p>
 *
 * <p>Values are read dynamically from the database, which allows adjustments
 * without code changes. All numeric values are normalized to {@code double}
 * for consistent handling.</p>
 */
public class GameParametersStorage {

    /**
     * Loads all game parameters as a generic key–value map.
     * <p>All numeric values (INTEGER, REAL) are converted to {@code double}.
     * The primary key column is not used.</p>
     *
     * @param c database connection
     * @return mapping of parameter names to their numeric values
     * @throws SQLException on database errors
     */
    public Map<String, Double> loadGameParametersMap(Connection c) throws SQLException {
        String sql = """
            SELECT *
            FROM game_default_parameters
        """;

        Map<String, Double> map = new HashMap<>();

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                ResultSetMetaData meta = rs.getMetaData();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    String col = meta.getColumnName(i);
                    if (!col.equals("game_default_parameters_id")) {
                        Object value = rs.getObject(i);
                        if (value instanceof Number n) {
                            map.put(col, n.doubleValue());
                        }
                    }
                }
            }
        }
        return map;
    }

    /**
     * Loads all game parameters and wraps them into a {@link GameParameters} object.
     *
     * @param c database connection
     * @return {@code GameParameters} instance containing the loaded configuration
     * @throws SQLException on database errors
     */
    public GameParameters loadGameParameters(Connection c) throws SQLException {
        Map<String, Double> map = loadGameParametersMap(c);
        return new GameParameters(map);
    }
}
