package com.reservation.dao;

import com.reservation.db.DatabaseManager;
import com.reservation.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Data Access Object for the {@code users} table.
 */
public class UserDao {

    private static final String FIND_BY_USERNAME_SQL =
            "SELECT id, username, password_hash, salt FROM users WHERE username = ?";

    private final DatabaseManager dbManager;

    public UserDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Looks up a user by exact username using a parameterised query.
     */
    public Optional<User> findByUsername(String username) throws SQLException {
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_USERNAME_SQL)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new User(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            rs.getString("salt")
                    ));
                }
            }
        }
        return Optional.empty();
    }
}
