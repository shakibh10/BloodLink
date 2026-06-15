package com.bloodlink.daoimpl;

import com.bloodlink.dao.NotificationDAO;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.Notification;
import com.bloodlink.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete JDBC implementation of the NotificationDAO interface.
 * Handles database operations for user notification records.
 */
public class NotificationDAOImpl implements NotificationDAO {

    @Override
    public void addNotification(Notification notification) {
        String sql = "INSERT INTO notifications (user_id, title, message, is_read, type) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, notification.getUserId());
            stmt.setString(2, notification.getTitle());
            stmt.setString(3, notification.getMessage());
            stmt.setBoolean(4, notification.isRead());
            stmt.setString(5, notification.getType());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Saving notification failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    notification.setNotificationId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Saving notification failed, no ID obtained.");
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Database error occurred while creating notification.", e);
        }
    }

    @Override
    public List<Notification> getNotificationsByUser(int userId) {
        String sql = "SELECT notification_id, user_id, title, message, is_read, type, created_at FROM notifications WHERE user_id = ? ORDER BY created_at DESC";
        List<Notification> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToNotification(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Database error occurred while retrieving notifications for user ID: " + userId, e);
        }
    }

    @Override
    public List<Notification> getUnreadNotifications(int userId) {
        String sql = "SELECT notification_id, user_id, title, message, is_read, type, created_at FROM notifications WHERE user_id = ? AND is_read = FALSE ORDER BY created_at DESC";
        List<Notification> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToNotification(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Database error occurred while retrieving unread notifications for user ID: " + userId, e);
        }
    }

    @Override
    public void markAsRead(int notificationId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE notification_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, notificationId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Database error occurred while updating notification ID: " + notificationId, e);
        }
    }

    @Override
    public void deleteNotification(int notificationId) {
        String sql = "DELETE FROM notifications WHERE notification_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, notificationId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Database error occurred while deleting notification ID: " + notificationId, e);
        }
    }

    @Override
    public int getUnreadCount(int userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Database error occurred while counting unread notifications for user ID: " + userId, e);
        }
    }

    /**
     * Helper to map a database row to a Notification object.
     */
    private Notification mapRowToNotification(ResultSet rs) throws SQLException {
        int notificationId = rs.getInt("notification_id");
        int userId = rs.getInt("user_id");
        String title = rs.getString("title");
        String message = rs.getString("message");
        boolean isRead = rs.getBoolean("is_read");
        String type = rs.getString("type");
        
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime createdAt = (ts != null) ? ts.toLocalDateTime() : null;

        return new Notification(notificationId, userId, title, message, isRead, type, createdAt);
    }
}
