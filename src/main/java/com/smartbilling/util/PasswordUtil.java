package com.smartbilling.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing utility using BCrypt.
 * Provides methods to hash, inspect, and verify passwords securely.
 */
public class PasswordUtil {

    private static final int BCRYPT_ROUNDS = 10;

    /**
     * Hash a plain-text password using BCrypt.
     *
     * @param plainPassword the password to hash
     * @return the BCrypt hashed password
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password must not be null or empty");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_ROUNDS));
    }

    /**
     * Check whether a stored password string looks like a BCrypt hash.
     *
     * @param storedPassword the stored password value
     * @return true if it starts with a standard BCrypt prefix
     */
    public static boolean isBcryptHash(String storedPassword) {
        return storedPassword != null
                && (storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$"));
    }

    /**
     * Verify a plain-text password against a BCrypt hash.
     *
     * @param plainPassword  the password to verify
     * @param hashedPassword the BCrypt hash to check against
     * @return true if the password matches the hash
     */
    public static boolean verifyPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || plainPassword.isEmpty() || !isBcryptHash(hashedPassword)) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }
}
