package com.smartbilling.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DBConnection SQL error diagnostics and null-safe helpers.
 */
class DBConnectionTest {

    @Test
    @DisplayName("Should diagnose MySQL authentication failures")
    void testDiagnoseAuthenticationFailure() {
        SQLException ex = new SQLException("Access denied", "28000", 1045);
        assertEquals("MySQL authentication failed for configured user", DBConnection.diagnoseSqlException(ex));
    }

    @Test
    @DisplayName("Should diagnose unknown MySQL database errors")
    void testDiagnoseUnknownDatabase() {
        SQLException ex = new SQLException("Unknown database 'smart_billing'", "42000", 1049);
        assertEquals("Target MySQL database does not exist", DBConnection.diagnoseSqlException(ex));
    }

    @Test
    @DisplayName("Should diagnose unreachable MySQL server errors")
    void testDiagnoseConnectionRefused() {
        SQLException ex = new SQLException("Communications link failure", "08S01", 0);
        assertEquals("Unable to reach MySQL server (connection refused or timed out)",
                DBConnection.diagnoseSqlException(ex));
    }

    @Test
    @DisplayName("Should ignore null connections in closeConnection and rollback")
    void testNullSafeConnectionHelpers() {
        assertDoesNotThrow(() -> DBConnection.closeConnection(null));
        assertDoesNotThrow(() -> DBConnection.rollback(null));
    }
}
