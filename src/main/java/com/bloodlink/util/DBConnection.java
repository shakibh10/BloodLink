package com.bloodlink.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Utility class to manage MySQL database connectivity.
 * Implements a thread-safe static initialization for loading database settings
 * and registers the MySQL JDBC driver.
 */
public class DBConnection {

    private static String dbUrl;
    private static String dbUsername;
    private static String dbPassword;

    // Static initialization block runs once when the class is loaded into memory
    static {
        try {
            // Explicitly load the MySQL Driver class to register it with the DriverManager
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("[DBConnection] MySQL JDBC Driver registered successfully.");
            reloadConnectionParameters();
        } catch (ClassNotFoundException e) {
            System.err.println("[DBConnection] MySQL JDBC Driver not found on classpath: " + e.getMessage());
            throw new ExceptionInInitializerError("JDBC Driver missing from dependencies: " + e.getMessage());
        }
    }

    /**
     * Reloads database connection settings from the configuration manager.
     * Allows system to apply settings instantly at runtime.
     */
    public static synchronized void reloadConnectionParameters() {
        dbUrl = ConfigManager.getProperty("db.url");
        dbUsername = ConfigManager.getProperty("db.username");
        dbPassword = ConfigManager.getProperty("db.password");
        System.out.println("[DBConnection] Connection parameters reloaded successfully: " + dbUrl);
    }

    // Private constructor to prevent instantiation (Utility Pattern)
    private DBConnection() {}

    /**
     * Obtains a new connection to the MySQL database.
     * 
     * @return a active Connection object
     * @throws SQLException if a database access error occurs or url is invalid
     */
    public static Connection getConnection() throws SQLException {
        if (dbUrl == null || dbUsername == null) {
            throw new SQLException("Database connection parameters are not initialized.");
        }
        return DriverManager.getConnection(dbUrl, dbUsername, dbPassword);
    }
}
