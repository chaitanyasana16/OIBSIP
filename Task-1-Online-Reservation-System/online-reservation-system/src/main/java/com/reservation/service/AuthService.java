package com.reservation.service;

import com.reservation.dao.UserDao;
import com.reservation.model.User;
import com.reservation.util.PasswordUtil;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Handles user authentication against the database using salted PBKDF2 hashes.
 */
public class AuthService {

    // Dummy salt/hash prevents obvious timing differences when a username does not exist.
    private static final String DUMMY_SALT = PasswordUtil.generateSalt();
    private static final String DUMMY_HASH = PasswordUtil.hashPassword("dummy-password".toCharArray(), DUMMY_SALT);

    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * Authenticates the supplied credentials. Returns the authenticated {@link User}
     * on success, or {@link Optional#empty()} if username or password is invalid.
     */
    public Optional<User> authenticate(String username, char[] password) throws SQLException {
        String trimmedUsername = username == null ? "" : username.trim();
        Optional<User> userOpt = userDao.findByUsername(trimmedUsername);

        if (userOpt.isEmpty()) {
            // Perform a dummy verification so response time does not leak username existence.
            PasswordUtil.verifyPassword(password, DUMMY_HASH, DUMMY_SALT);
            return Optional.empty();
        }

        User user = userOpt.get();
        boolean valid = PasswordUtil.verifyPassword(password, user.passwordHash(), user.salt());
        return valid ? Optional.of(user) : Optional.empty();
    }
}
