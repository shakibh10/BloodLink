package com.bloodlink.dao;

import com.bloodlink.model.Notification;
import java.util.List;

/**
 * Data Access Object Interface for the Notification entity.
 * Defines persistence contracts for managing user notifications.
 */
public interface NotificationDAO {

    /**
     * Persists a new notification.
     *
     * @param notification the Notification model to save
     */
    void addNotification(Notification notification);

    /**
     * Retrieves all notifications for a specific user ID.
     *
     * @param userId the user recipient ID
     * @return a List of notifications
     */
    List<Notification> getNotificationsByUser(int userId);

    /**
     * Retrieves all unread notifications for a specific user ID.
     *
     * @param userId the user recipient ID
     * @return a List of unread notifications
     */
    List<Notification> getUnreadNotifications(int userId);

    /**
     * Marks a specific notification as read.
     *
     * @param notificationId the notification ID
     */
    void markAsRead(int notificationId);

    /**
     * Deletes a notification by its unique ID.
     *
     * @param notificationId the notification ID
     */
    void deleteNotification(int notificationId);

    /**
     * Gets the count of unread notifications for a user.
     *
     * @param userId the user recipient ID
     * @return count of unread notifications
     */
    int getUnreadCount(int userId);
}
