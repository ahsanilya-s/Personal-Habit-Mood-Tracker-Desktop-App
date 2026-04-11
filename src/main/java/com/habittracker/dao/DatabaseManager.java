package com.habittracker.dao;

import java.io.File;
import java.sql.*;
import java.util.logging.Logger;

/**
 * DatabaseManager — Singleton pattern.
 * Uses SQLite: no server, no config, just a .db file next to the JAR.
 * Perfect for non-tech users.
 */
public class DatabaseManager {

    private static final Logger LOGGER = Logger.getLogger(DatabaseManager.class.getName());
    private static DatabaseManager instance;
    private Connection connection;

    // SQLite DB file path — stored in user's home directory
    private static final String DB_DIR = System.getProperty("user.home") + File.separator + "HabitTracker";
    private static final String DB_PATH = DB_DIR + File.separator + "habittracker.db";

    private DatabaseManager() {}

    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public void initializeDatabase() {
        try {
            // Create folder if not exists
            File dir = new File(DB_DIR);
            if (!dir.exists()) dir.mkdirs();

            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + DB_PATH);
            connection.setAutoCommit(true);

            createTables();
            insertDefaultGoals();
            LOGGER.info("Database initialized at: " + DB_PATH);
        } catch (Exception e) {
            LOGGER.severe("DB Init failed: " + e.getMessage());
            throw new RuntimeException("Failed to initialize database: " + e.getMessage(), e);
        }
    }

    private void createTables() throws SQLException {
        Statement stmt = connection.createStatement();

        // Goals table — user-defined habit goals
        stmt.execute("""
            CREATE TABLE IF NOT EXISTS goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                sort_order INTEGER DEFAULT 0,
                active INTEGER DEFAULT 1
            )
        """);

        // Daily completions — one row per goal per day
        stmt.execute("""
            CREATE TABLE IF NOT EXISTS daily_completions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                goal_id INTEGER NOT NULL,
                year INTEGER NOT NULL,
                month INTEGER NOT NULL,
                day INTEGER NOT NULL,
                completed INTEGER DEFAULT 0,
                FOREIGN KEY (goal_id) REFERENCES goals(id),
                UNIQUE(goal_id, year, month, day)
            )
        """);

        // Daily mood — one row per day
        stmt.execute("""
            CREATE TABLE IF NOT EXISTS daily_mood (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                year INTEGER NOT NULL,
                month INTEGER NOT NULL,
                day INTEGER NOT NULL,
                mood TEXT,
                UNIQUE(year, month, day)
            )
        """);

        stmt.close();
    }

    private void insertDefaultGoals() throws SQLException {
        // Check if goals already exist
        PreparedStatement check = connection.prepareStatement("SELECT COUNT(*) FROM goals");
        ResultSet rs = check.executeQuery();
        int count = rs.getInt(1);
        rs.close();
        check.close();

        if (count == 0) {
            String[] defaultGoals = {
                "Read for 10 minutes",
                "Write or journal for 5 minutes",
                "Plan tomorrow's tasks",
                "Walk 5,000+ steps",
                "Drink 2L of water",
                "Eat at least one healthy meal",
                "Sleep at least 7 hours",
                "Meditate for 5 minutes",
                "Write 3 things I am grateful for",
                "Do something creative",
                "Declutter or clean for 5 minutes"
            };

            PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO goals (name, sort_order) VALUES (?, ?)"
            );
            for (int i = 0; i < defaultGoals.length; i++) {
                insert.setString(1, defaultGoals[i]);
                insert.setInt(2, i);
                insert.executeUpdate();
            }
            insert.close();
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public String getDbPath() {
        return DB_PATH;
    }

    public void resetDatabase() {
        try {
            closeConnection();
            File dbFile = new File(DB_PATH);
            if (dbFile.exists()) dbFile.delete();
            instance = null; // reset singleton so next getInstance() is fresh
        } catch (Exception e) {
            LOGGER.severe("resetDatabase failed: " + e.getMessage());
        }
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            LOGGER.warning("Error closing connection: " + e.getMessage());
        }
    }
}
