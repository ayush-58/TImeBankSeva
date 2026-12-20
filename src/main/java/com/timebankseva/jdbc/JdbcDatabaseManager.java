package com.timebankseva.jdbc;

import com.timebankseva.util.AppConstants;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Raw JDBC Connection Manager for the TimeBank Seva Swing Desktop GUI and CLI tools.
 * Demonstrates {@link DriverManager}, environment-based credentials, and explicit driver loading.
 */
public final class JdbcDatabaseManager {
    private static final String URL = System.getenv().getOrDefault("DB_URL", AppConstants.DEFAULT_DB_URL);
    private static final String USER = System.getenv().getOrDefault("DB_USERNAME", AppConstants.DEFAULT_DB_USER);
    private static final String PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "");

    private JdbcDatabaseManager() {
    }

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new ExceptionInInitializerError("MySQL JDBC Driver not found on classpath: " + ex.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static Connection getConnection(String url, String user, String password) throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public static String getConfiguredUrl() {
        return URL;
    }

    public static String getConfiguredUser() {
        return USER;
    }

    public static boolean hasConfiguredPassword() {
        return PASSWORD != null && !PASSWORD.isEmpty();
    }
}
