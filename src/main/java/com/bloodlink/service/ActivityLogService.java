package com.bloodlink.service;

import com.bloodlink.dao.ActivityLogDAO;
import com.bloodlink.daoimpl.ActivityLogDAOImpl;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.ActivityLog;

import java.util.List;

/**
 * Service class coordinating business operations for system audit logging.
 * Connects other application services to the ActivityLog persistence layer.
 */
public class ActivityLogService {

    private final ActivityLogDAO activityLogDAO;

    /**
     * Default constructor using concrete JDBC DAO.
     */
    public ActivityLogService() {
        this.activityLogDAO = new ActivityLogDAOImpl();
    }

    /**
     * Injectable constructor for testing.
     */
    public ActivityLogService(ActivityLogDAO activityLogDAO) {
        this.activityLogDAO = activityLogDAO;
    }

    /**
     * Logs a system activity event to the database.
     *
     * @param username the operator username
     * @param actionType the action category (e.g. 'LOGIN', 'DONATION_RECORD')
     * @param description specific detail message of the action
     */
    public void logActivity(String username, String actionType, String description) {
        if (username == null || username.trim().isEmpty()) {
            username = "SYSTEM";
        }
        if (actionType == null || actionType.trim().isEmpty()) {
            throw new ValidationException("Activity log category actionType cannot be empty.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Activity log description cannot be empty.");
        }

        ActivityLog log = new ActivityLog(username.trim(), actionType.trim().toUpperCase(), description.trim());
        activityLogDAO.save(log);
    }

    /**
     * Retrieves all recorded activity logs.
     *
     * @return list of audit logs
     */
    public List<ActivityLog> getAllLogs() {
        return activityLogDAO.findAll();
    }

    /**
     * Filters audit logs by operator username.
     *
     * @param username operator username
     * @return list of matching audit logs
     */
    public List<ActivityLog> getLogsByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return getAllLogs();
        }
        return activityLogDAO.findByUsername(username.trim());
    }

    /**
     * Filters audit logs by action category.
     *
     * @param actionType action category (e.g. 'LOGIN')
     * @return list of matching audit logs
     */
    public List<ActivityLog> getLogsByActionType(String actionType) {
        if (actionType == null || actionType.trim().isEmpty()) {
            return getAllLogs();
        }
        return activityLogDAO.findByActionType(actionType.trim().toUpperCase());
    }
}
