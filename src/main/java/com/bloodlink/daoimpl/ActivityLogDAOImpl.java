package com.bloodlink.daoimpl;

import com.bloodlink.dao.ActivityLogDAO;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.ActivityLog;
import com.bloodlink.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete JDBC implementation of the ActivityLogDAO interface.
 * Handles database operations for system activity and audit trail records.
 */
public class ActivityLogDAOImpl implements ActivityLogDAO {

    @Override
    public void save(ActivityLog log) {
        String sql = "INSERT INTO activity_logs (username, action_type, description) VALUES (?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, log.getUsername());
            stmt.setString(2, log.getActionType());
            stmt.setString(3, log.getDescription());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Saving activity log failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    log.setId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Saving activity log failed, no ID obtained.");
                }
            }

            System.out.println("[ActivityLogDAOImpl] Activity log saved. ID: " + log.getId());

        } catch (SQLException e) {
            System.err.println("[ActivityLogDAOImpl] Error saving activity log: " + e.getMessage());
            throw new DatabaseException("Database error occurred while writing activity log.", e);
        }
    }

    @Override
    public List<ActivityLog> findAll() {
        String sql = "SELECT id, username, action_type, description, timestamp FROM activity_logs ORDER BY timestamp DESC";
        List<ActivityLog> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToLog(rs));
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[ActivityLogDAOImpl] Error retrieving all activity logs: " + e.getMessage());
            throw new DatabaseException("Database error occurred while loading system logs.", e);
        }
    }

    @Override
    public List<ActivityLog> findByUsername(String username) {
        String sql = "SELECT id, username, action_type, description, timestamp FROM activity_logs WHERE username = ? ORDER BY timestamp DESC";
        List<ActivityLog> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToLog(rs));
                }
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[ActivityLogDAOImpl] Error finding activity logs by username: " + e.getMessage());
            throw new DatabaseException("Database error occurred while filtering audit logs for operator: " + username, e);
        }
    }

    @Override
    public List<ActivityLog> findByActionType(String actionType) {
        String sql = "SELECT id, username, action_type, description, timestamp FROM activity_logs WHERE action_type = ? ORDER BY timestamp DESC";
        List<ActivityLog> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, actionType);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToLog(rs));
                }
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[ActivityLogDAOImpl] Error finding activity logs by action type: " + e.getMessage());
            throw new DatabaseException("Database error occurred while filtering audit logs by action category: " + actionType, e);
        }
    }

    /**
     * Helper to map database rows to ActivityLog instances.
     */
    private ActivityLog mapRowToLog(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String username = rs.getString("username");
        String actionType = rs.getString("action_type");
        String description = rs.getString("description");
        
        Timestamp ts = rs.getTimestamp("timestamp");
        LocalDateTime timestamp = (ts != null) ? ts.toLocalDateTime() : null;

        return new ActivityLog(id, username, actionType, description, timestamp);
    }
}
