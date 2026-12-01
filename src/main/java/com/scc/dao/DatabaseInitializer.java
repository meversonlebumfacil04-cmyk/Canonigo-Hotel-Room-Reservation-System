package com.scc.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {
    public static void initializeDatabase() {
        String createUsersTableSQL = "CREATE TABLE IF NOT EXISTS users (" +
                "user_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT UNIQUE NOT NULL, " +
                "password_hash TEXT NOT NULL, " +
                "role TEXT NOT NULL, " +
                "status TEXT NOT NULL" +
                ");";

        // [NEW - Deliverable 8] Audit trail table
        String createActivityLogsTableSQL = "CREATE TABLE IF NOT EXISTS activity_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "action_type TEXT NOT NULL, " +
                "description TEXT NOT NULL, " +
                "timestamp TEXT DEFAULT (datetime('now','localtime')), " +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                ");";

        // [NEW - Deliverable 8] Domain table for the hotel reservation business process
        String createReservationsTableSQL = "CREATE TABLE IF NOT EXISTS reservations (" +
                "reservation_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "guest_name TEXT NOT NULL, " +
                "room_type TEXT NOT NULL, " +
                "nights INTEGER NOT NULL CHECK (nights > 0), " +
                "total_amount REAL NOT NULL CHECK (total_amount > 0), " +
                "status TEXT NOT NULL DEFAULT 'BOOKED' " +
                "CHECK (status IN ('BOOKED','CHECKED_IN','CHECKED_OUT','CANCELLED')), " +
                "created_by INTEGER NOT NULL, " +
                "created_at TEXT DEFAULT (datetime('now','localtime')), " +
                "FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE CASCADE" +
                ");";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createUsersTableSQL);
            stmt.execute(createActivityLogsTableSQL);
            stmt.execute(createReservationsTableSQL);

            // Seed the first Admin (APPROVED) so a fresh database is never locked out.
            // Does nothing if the username already exists.
            String seedAdminSQL = "INSERT OR IGNORE INTO users (username, password_hash, role, status) VALUES (?, ?, ?, 'APPROVED')";
            try (PreparedStatement pstmt = conn.prepareStatement(seedAdminSQL)) {
                pstmt.setString(1, "admin");
                pstmt.setString(2, "admin123");
                pstmt.setString(3, "System Administrator");
                pstmt.executeUpdate();
            }
            System.out.println("Database and tables initialized successfully.");
        } catch (SQLException e) {
            System.out.println("Database initialization error: " + e.getMessage());
        }
    }
}
