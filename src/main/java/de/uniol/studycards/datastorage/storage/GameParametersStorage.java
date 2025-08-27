package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.common.GameParameters;

import java.sql.*;
import java.util.*;

public class GameParametersStorage {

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

    public GameParameters loadGameParameters(Connection c) throws SQLException {
        Map<String, Double> map = loadGameParametersMap(c);
        return new GameParameters(map);
    }
}
