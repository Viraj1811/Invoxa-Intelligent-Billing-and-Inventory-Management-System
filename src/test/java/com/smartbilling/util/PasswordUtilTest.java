package com.smartbilling.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PasswordUtil BCrypt hashing and verification.
 */
class PasswordUtilTest {

    @Test
    @DisplayName("Should hash password with BCrypt and verify match")
    void testHashAndVerifyPassword() {
        String hash = PasswordUtil.hashPassword("Invoxa@2026");

        assertNotNull(hash);
        assertTrue(PasswordUtil.isBcryptHash(hash));
        assertTrue(PasswordUtil.verifyPassword("Invoxa@2026", hash));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash));
    }

    @Test
    @DisplayName("Should reject null or blank password when hashing")
    void testHashRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword("   "));
    }

    @Test
    @DisplayName("Should safely return false for null, empty, or non-BCrypt hashes")
    void testVerifySafelyHandlesNonBcryptInputs() {
        assertFalse(PasswordUtil.isBcryptHash(null));
        assertFalse(PasswordUtil.isBcryptHash("plainText123"));
        assertFalse(PasswordUtil.verifyPassword(null, "$2a$10$something"));
        assertFalse(PasswordUtil.verifyPassword("admin123", "admin123"));
        assertFalse(PasswordUtil.verifyPassword("admin123", null));
    }
}
