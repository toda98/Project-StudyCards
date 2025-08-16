package de.uniol.studycards.datastorage;

import java.sql.*;

public class DatabaseManager {
    private final String url;

    public DatabaseManager(String dbFilePath) {
        this.url = "jdbc:sqlite:" + dbFilePath;
    }

    public Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        c.setAutoCommit(false);
        return c;
    }
}
