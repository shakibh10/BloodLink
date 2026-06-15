package com.bloodlink.dao;

import com.bloodlink.model.ActivityLog;
import java.util.List;

/**
 * Data Access Object Interface for the ActivityLog entity.
 * Defines persistence contracts for writing and retrieving system audit trails.
 */
public interface ActivityLogDAO {

    /**
     * Persists a new system activity log.
     *
     * @param log the ActivityLog model to save
     */
    void save(ActivityLog log);

    /**
     * Retrieves all activity logs recorded in the system, sorted by timestamp descending.
     *
     * @return a List of all audit logs
     */
    List<ActivityLog> findAll();

    /**
     * Retrieves activity logs matching a specific operator username.
     *
     * @param username the actor's username
     * @return a List of matching audit logs
     */
    List<ActivityLog> findByUsername(String username);

    /**
     * Retrieves activity logs matching a specific action category.
     *
     * @param actionType the type of event (e.g. 'LOGIN', 'DONATION_RECORD')
     * @return a List of matching audit logs
     */
    List<ActivityLog> findByActionType(String actionType);
}
