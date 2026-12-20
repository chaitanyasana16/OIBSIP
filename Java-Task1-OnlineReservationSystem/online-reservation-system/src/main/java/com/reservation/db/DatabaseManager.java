package com.reservation.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Factory for SQLite JDBC connections.
 * Always enables {@code PRAGMA foreign_keys = ON} on every connection returned.
 */
public final class DatabaseManager {

    private static final String DEFAULT_DB_URL = "jdbc:sqlite:reservation.db";
    private final String jdbcUrl;

    public DatabaseManager() {
        this(DEFAULT_DB_URL);
    }

    public DatabaseManager(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    /**
     * Opens a new SQLite connection with foreign key enforcement enabled.
     * Callers MUST close the connection using try-with-resources.
     */
    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (PreparedStatement pragma = connection.prepareStatement("PRAGMA foreign_keys = ON")) {
            pragma.execute();
        }
        return connection;
    }
}
