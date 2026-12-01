package com.scc.dao;

import com.scc.model.Reservation;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Domain DAO for hotel reservations. Logs RESERVATION_CREATED and RESERVATION_STATUS_UPDATED. */
public class ReservationDao {
    private final ActivityLogDao activityLogDao;

    public ReservationDao(ActivityLogDao activityLogDao) {
        this.activityLogDao = activityLogDao;
    }

    /** Creates a BOOKED reservation. Returns the new reservation ID, or -1 on failure. */
    public int createReservation(int staffUserId, String guestName, String roomType, int nights, double totalAmount) {
        String sql = "INSERT INTO reservations (guest_name, room_type, nights, total_amount, status, created_by) "
                + "VALUES (?, ?, ?, ?, 'BOOKED', ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, guestName);
            pstmt.setString(2, roomType);
            pstmt.setInt(3, nights);
            pstmt.setDouble(4, totalAmount);
            pstmt.setInt(5, staffUserId);
            pstmt.executeUpdate();
            int newId = -1;
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    newId = keys.getInt(1);
                }
            }
            if (newId > 0) {
                activityLogDao.logAction(staffUserId, "RESERVATION_CREATED",
                        String.format("Created reservation #%d for %s - %s x %d night(s) - Total: P%,.2f",
                                newId, guestName, roomType, nights, totalAmount));
            }
            return newId;
        } catch (SQLException e) {
            System.out.println("Reservation error: " + e.getMessage());
            return -1;
        }
    }

    /** Moves a reservation to a new status (allowed transitions only). Logs the change. */
    public boolean updateStatus(int staffUserId, int reservationId, String newStatus) {
        Reservation current = getReservationById(reservationId);
        if (current == null || !current.allowedNextStatuses().contains(newStatus)) {
            return false;
        }
        String sql = "UPDATE reservations SET status = ? WHERE reservation_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newStatus);
            pstmt.setInt(2, reservationId);
            boolean updated = pstmt.executeUpdate() > 0;
            if (updated) {
                activityLogDao.logAction(staffUserId, "RESERVATION_STATUS_UPDATED",
                        "Updated Reservation #" + reservationId + " status from "
                                + current.status() + " to " + newStatus);
            }
            return updated;
        } catch (SQLException e) {
            System.out.println("Status update error: " + e.getMessage());
            return false;
        }
    }

    public Reservation getReservationById(int reservationId) {
        String sql = "SELECT * FROM reservations WHERE reservation_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, reservationId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error fetching reservation: " + e.getMessage());
        }
        return null;
    }

    public List<Reservation> getAllReservations() {
        List<Reservation> list = new ArrayList<>();
        String sql = "SELECT * FROM reservations ORDER BY reservation_id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching reservations: " + e.getMessage());
        }
        return list;
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        return new Reservation(
                rs.getInt("reservation_id"),
                rs.getString("guest_name"),
                rs.getString("room_type"),
                rs.getInt("nights"),
                rs.getDouble("total_amount"),
                rs.getString("status"),
                rs.getInt("created_by"),
                rs.getString("created_at")
        );
    }
}
