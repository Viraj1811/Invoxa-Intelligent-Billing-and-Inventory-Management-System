package com.smartbilling.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Database connection utility class.
 * Reads connection parameters from db.properties and provides JDBC connections
 * with structured configuration validation and error diagnostics.
 */
public class DBConnection {

    private static final Logger LOGGER = Logger.getLogger(DBConnection.class.getName());
    private static final int LOGIN_TIMEOUT_SECONDS = 10;

    private static String URL;
    private static String USERNAME;
    private static String PASSWORD;
    private static String DRIVER;

    // Load and validate database properties on class initialization
    static {
        try (InputStream input = DBConnection.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (input == null) {
                throw new IllegalStateException("db.properties not found in classpath");
            }
            Properties props = new Properties();
            props.load(input);

            DRIVER = requireProperty(props, "db.driver");
            URL = requireProperty(props, "db.url");
            USERNAME = requireProperty(props, "db.username");
            PASSWORD = props.getProperty("db.password");
            if (PASSWORD == null) {
                throw new IllegalStateException("Missing required property 'db.password' in db.properties");
            }

            Class.forName(DRIVER);
            DriverManager.setLoginTimeout(LOGIN_TIMEOUT_SECONDS);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to initialize database configuration", e);
            throw new ExceptionInInitializerError(e);
        }
    }

    private static String requireProperty(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Missing or empty required property '" + key + "' in db.properties");
        }
        return value.trim();
    }

    /**
     * Get a new database connection.
     * Caller is responsible for closing the connection.
     *
     * @return a new JDBC Connection
     * @throws SQLException if connection fails
     */
    public static Connection getConnection() throws SQLException {
        if (URL == null || USERNAME == null || PASSWORD == null) {
            throw new SQLException("Database configuration is not initialized", "08001");
        }
        try {
            return DriverManager.getConnection(URL, USERNAME, PASSWORD);
        } catch (SQLException e) {
            String diagnostic = diagnoseSqlException(e);
            LOGGER.log(Level.SEVERE, diagnostic + " [SQLState=" + e.getSQLState()
                    + ", ErrorCode=" + e.getErrorCode() + "]", e);
            throw new SQLException(diagnostic + ": " + e.getMessage(), e.getSQLState(), e.getErrorCode(), e);
        }
    }

    /**
     * Test whether the configured MySQL database is currently reachable.
     *
     * @return true if a valid connection can be established
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(5);
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Database connectivity check failed: " + e.getMessage());
            return false;
        }
    }

    static String diagnoseSqlException(SQLException e) {
        String sqlState = e.getSQLState();
        int errorCode = e.getErrorCode();

        if ("28000".equals(sqlState) || errorCode == 1045) {
            return "MySQL authentication failed for configured user";
        }
        if (errorCode == 1049 || ("42000".equals(sqlState) && e.getMessage() != null
                && e.getMessage().toLowerCase().contains("unknown database"))) {
            return "Target MySQL database does not exist";
        }
        if (sqlState != null && sqlState.startsWith("08")) {
            return "Unable to reach MySQL server (connection refused or timed out)";
        }
        return "MySQL connection error";
    }

    /**
     * Safely close a connection, ignoring null and exceptions.
     *
     * @param connection the connection to close
     */
    public static void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Error closing database connection: " + e.getMessage(), e);
            }
        }
    }

    /**
     * Rollback a connection safely, ignoring null and exceptions.
     *
     * @param connection the connection to rollback
     */
    public static void rollback(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Error rolling back transaction: " + e.getMessage(), e);
            }
        }
    }
}
