package com.smartbilling.service;

import com.smartbilling.dao.UserDAO;
import com.smartbilling.model.User;
import com.smartbilling.util.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * Service layer for admin authentication and user registration.
 * Validates credentials, verifies BCrypt hashes (with legacy plain-text
 * fallback), enforces ADMIN role authorization, and strips credentials
 * from returned User objects.
 */
@Service
public class AuthService {

    public static final int MIN_USERNAME_LENGTH = 3;
    public static final int MAX_USERNAME_LENGTH = 50;
    public static final int MIN_LOGIN_PASSWORD_LENGTH = 4;
    public static final int MIN_REGISTER_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 72;
    public static final String ADMIN_ROLE = "ADMIN";

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");

    @Autowired
    private UserDAO userDAO;

    /**
     * Validate login form input before querying the database.
     *
     * @param username raw username input
     * @param password raw password input
     * @return validation error message, or null when input is valid
     */
    public String validateLoginInput(String username, String password) {
        String trimmedUsername = username != null ? username.trim() : "";
        if (trimmedUsername.isEmpty()) {
            return "Username is required";
        }
        if (trimmedUsername.length() < MIN_USERNAME_LENGTH
                || trimmedUsername.length() > MAX_USERNAME_LENGTH
                || !USERNAME_PATTERN.matcher(trimmedUsername).matches()) {
            return "Username must be 3-50 characters and contain only letters, numbers, dots, underscores, or hyphens";
        }
        if (password == null || password.trim().isEmpty()) {
            return "Password is required";
        }
        if (password.length() < MIN_LOGIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            return "Password must be between " + MIN_LOGIN_PASSWORD_LENGTH + " and " + MAX_PASSWORD_LENGTH + " characters";
        }
        return null;
    }

    /**
     * Authenticate an admin user by username and password.
     *
     * @param username the username
     * @param password the plain-text password
     * @return sanitized User (password cleared), or null if validation/authentication fails
     */
    public User authenticate(String username, String password) {
        if (validateLoginInput(username, password) != null) {
            return null;
        }

        User user = userDAO.findByUsername(username.trim());
        if (user == null || !isAdminUser(user)) {
            return null;
        }

        String storedPassword = user.getPassword();
        if (storedPassword == null || storedPassword.isEmpty()) {
            return null;
        }

        // Support BCrypt-hashed passwords and legacy plain-text records.
        boolean matched = PasswordUtil.isBcryptHash(storedPassword)
                ? PasswordUtil.verifyPassword(password, storedPassword)
                : password.equals(storedPassword);

        if (!matched) {
            return null;
        }

        return sanitizeUser(user);
    }

    /**
     * Register a new admin user with validated username and BCrypt-hashed password.
     *
     * @param username the username
     * @param password the plain-text password
     * @return the created User ID
     */
    public int registerUser(String username, String password) {
        String trimmedUsername = username != null ? username.trim() : "";
        if (trimmedUsername.isEmpty()
                || trimmedUsername.length() < MIN_USERNAME_LENGTH
                || trimmedUsername.length() > MAX_USERNAME_LENGTH
                || !USERNAME_PATTERN.matcher(trimmedUsername).matches()) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and contain only letters, numbers, dots, underscores, or hyphens");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }
        if (password.length() < MIN_REGISTER_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be between " + MIN_REGISTER_PASSWORD_LENGTH + " and " + MAX_PASSWORD_LENGTH + " characters");
        }

        // Check if username already exists
        User existing = userDAO.findByUsername(trimmedUsername);
        if (existing != null) {
            throw new IllegalArgumentException("Username already exists");
        }

        User user = new User();
        user.setUsername(trimmedUsername);
        user.setPassword(PasswordUtil.hashPassword(password));
        user.setRole(ADMIN_ROLE);

        int createdId = userDAO.insert(user);
        if (createdId <= 0) {
            throw new IllegalStateException("Failed to persist new admin user");
        }
        return createdId;
    }

    private boolean isAdminUser(User user) {
        return user.getRole() != null && ADMIN_ROLE.equalsIgnoreCase(user.getRole().trim());
    }

    private User sanitizeUser(User source) {
        return new User(
                source.getId(),
                source.getUsername(),
                null,
                source.getRole(),
                source.getCreatedAt()
        );
    }
}
