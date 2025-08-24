package de.uniol.studycards.datastorage;

import java.sql.*;

/**
 * Thin helper for obtaining JDBC connections to an SQLite database.
 * <p>
 * Each returned connection has SQLite foreign keys enforced and
 * auto-commit disabled. Callers are responsible for commit/rollback
 * and closing the connection.
 * </p>
 */
public class DatabaseManager {
    private final String url;

    /**
     * Creates a manager for the given SQLite database file.
     * The JDBC URL is formed as {@code jdbc:sqlite:<dbFilePath>}.
     *
     * @param dbFilePath path to the SQLite database file (or {@code :memory:})
     */
    public DatabaseManager(String dbFilePath) {
        this.url = "jdbc:sqlite:" + dbFilePath;
    }

    /**
     * Opens a new JDBC connection to the configured SQLite database,
     * enables foreign key constraints, and sets auto-commit to {@code false}.
     *
     * @return an open {@link Connection} with foreign keys ON and auto-commit OFF
     * @throws SQLException if the connection or initialization fails
     */
    public Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        c.setAutoCommit(false);
        return c;
    }
}
