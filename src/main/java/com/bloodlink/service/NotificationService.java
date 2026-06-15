package com.bloodlink.service;

import com.bloodlink.dao.NotificationDAO;
import com.bloodlink.daoimpl.NotificationDAOImpl;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.Notification;

import java.util.List;

/**
 * Service class coordinating business operations for user notifications.
 * Connects UI controllers to the Notification persistence layer.
 */
public class NotificationService {

    private final NotificationDAO notificationDAO;

    public NotificationService() {
        this.notificationDAO = new NotificationDAOImpl();
    }

    public NotificationService(NotificationDAO notificationDAO) {
        this.notificationDAO = notificationDAO;
    }

    /**
     * Generic method to create and persist a new notification.
     */
    public void createNotification(int userId, String title, String message, String type) {
        if (title == null || title.trim().isEmpty()) {
            throw new ValidationException("Notification title cannot be empty.");
        }
        if (message == null || message.trim().isEmpty()) {
            throw new ValidationException("Notification message body cannot be empty.");
        }
        if (type == null || type.trim().isEmpty()) {
            type = "SYSTEM";
        }

        Notification notification = new Notification(userId, title.trim(), message.trim(), type.trim().toUpperCase());
        notificationDAO.addNotification(notification);
    }

    public void sendEmergencyRequestNotification(int userId, String bloodGroup, String location) {
        String title = "Emergency Blood Request";
        String message = String.format("An emergency request for %s blood has been made near %s. Your help is needed immediately!", bloodGroup, location);
        createNotification(userId, title, message, "EMERGENCY");
    }

    public void sendRequestAcceptedNotification(int patientId, String donorName) {
        String title = "Blood Request Accepted";
        String message = String.format("Good news! Donor %s has accepted your blood request.", donorName);
        createNotification(patientId, title, message, "SYSTEM");
    }

    public void sendRequestCompletedNotification(int donorId, String patientName) {
        String title = "Donation Completed";
        String message = String.format("Thank you for your life-saving donation to %s. You are a hero!", patientName);
        createNotification(donorId, title, message, "SYSTEM");
    }

    public void sendEligibilityNotification(int userId) {
        String title = "You are Eligible to Donate";
        String message = "It has been 90+ days since your last donation. You are now eligible to donate blood again and save lives.";
        createNotification(userId, title, message, "ELIGIBILITY");
    }

    public void sendNewDonorNotification(int adminId, String donorName) {
        String title = "New Donor Registration";
        String message = String.format("A new donor, %s, has joined the BloodLink network.", donorName);
        createNotification(adminId, title, message, "SYSTEM");
    }

    public List<Notification> getUserNotifications(int userId) {
        return notificationDAO.getNotificationsByUser(userId);
    }

    public void markNotificationAsRead(int notificationId) {
        notificationDAO.markAsRead(notificationId);
    }

    public int getUnreadCount(int userId) {
        return notificationDAO.getUnreadCount(userId);
    }
    
    public void deleteNotification(int id) {
        notificationDAO.deleteNotification(id);
    }
}
