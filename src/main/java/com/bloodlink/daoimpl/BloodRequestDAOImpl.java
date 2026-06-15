package com.bloodlink.daoimpl;

import com.bloodlink.dao.BloodRequestDAO;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete JDBC implementation of the BloodRequestDAO interface.
 * Implements CRUD operations and filter queries on the 'blood_requests' table.
 */
public class BloodRequestDAOImpl implements BloodRequestDAO {

    @Override
    public void save(BloodRequest request) {
        String sql = "INSERT INTO blood_requests (seeker_id, patient_name, blood_group, location, urgency_level, status, required_date) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, request.getSeekerId());
            stmt.setString(2, request.getPatientName());
            stmt.setString(3, request.getBloodGroup());
            stmt.setString(4, request.getLocation());
            stmt.setString(5, request.getUrgencyLevel().name());
            stmt.setString(6, request.getStatus().name());
            stmt.setDate(7, Date.valueOf(request.getRequiredDate()));

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Creating blood request failed, no rows affected.");
            }

            // Fetch auto-increment ID
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    request.setId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Creating blood request failed, no ID obtained.");
                }
            }
            System.out.println("[BloodRequestDAOImpl] Blood request saved. ID: " + request.getId());

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error saving request: " + e.getMessage());
            throw new DatabaseException("Database error occurred while submitting blood request.", e);
        }
    }

    @Override
    public BloodRequest findById(int id) {
        String sql = "SELECT id, seeker_id, patient_name, blood_group, location, urgency_level, status, requested_at, required_date FROM blood_requests WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToRequest(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error finding request by ID: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving blood request ID: " + id, e);
        }
    }

    @Override
    public List<BloodRequest> findBySeekerId(int seekerId) {
        String sql = "SELECT id, seeker_id, patient_name, blood_group, location, urgency_level, status, requested_at, required_date FROM blood_requests WHERE seeker_id = ?";
        List<BloodRequest> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, seekerId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToRequest(rs));
                }
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error finding requests by Seeker: " + e.getMessage());
            throw new DatabaseException("Database error occurred while loading requests for Seeker ID: " + seekerId, e);
        }
    }

    @Override
    public List<BloodRequest> findAll() {
        String sql = "SELECT id, seeker_id, patient_name, blood_group, location, urgency_level, status, requested_at, required_date FROM blood_requests";
        List<BloodRequest> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToRequest(rs));
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error loading all requests: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving all blood requests.", e);
        }
    }

    @Override
    public List<BloodRequest> findPendingRequests() {
        String sql = "SELECT id, seeker_id, patient_name, blood_group, location, urgency_level, status, requested_at, required_date FROM blood_requests WHERE status = 'PENDING'";
        List<BloodRequest> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToRequest(rs));
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error loading pending requests: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving pending blood requests.", e);
        }
    }

    @Override
    public List<BloodRequest> searchRequests(String bloodGroup, String location, BloodRequest.RequestStatus status) {
        StringBuilder sql = new StringBuilder(
            "SELECT id, seeker_id, patient_name, blood_group, location, urgency_level, status, requested_at, required_date FROM blood_requests WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        // Append filters dynamically
        if (bloodGroup != null && !bloodGroup.trim().isEmpty()) {
            sql.append(" AND blood_group = ?");
            params.add(bloodGroup.trim());
        }
        if (location != null && !location.trim().isEmpty()) {
            sql.append(" AND location LIKE ?");
            params.add("%" + location.trim() + "%");
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }

        List<BloodRequest> matchingRequests = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            // Bind accumulated parameters
            for (int i = 0; i < params.size(); i++) {
                stmt.setString(i + 1, (String) params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    matchingRequests.add(mapRowToRequest(rs));
                }
            }
            return matchingRequests;

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error searching requests: " + e.getMessage());
            throw new DatabaseException("Database error occurred during blood request search.", e);
        }
    }

    @Override
    public void update(BloodRequest request) {
        String sql = "UPDATE blood_requests SET seeker_id = ?, patient_name = ?, blood_group = ?, location = ?, urgency_level = ?, status = ?, required_date = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, request.getSeekerId());
            stmt.setString(2, request.getPatientName());
            stmt.setString(3, request.getBloodGroup());
            stmt.setString(4, request.getLocation());
            stmt.setString(5, request.getUrgencyLevel().name());
            stmt.setString(6, request.getStatus().name());
            stmt.setDate(7, Date.valueOf(request.getRequiredDate()));
            stmt.setInt(8, request.getId());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Updating request failed, record not found.");
            }
            System.out.println("[BloodRequestDAOImpl] Blood request updated. ID: " + request.getId());

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error updating request: " + e.getMessage());
            throw new DatabaseException("Database error occurred while updating blood request ID: " + request.getId(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM blood_requests WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Deleting request failed, record not found.");
            }
            System.out.println("[BloodRequestDAOImpl] Blood request deleted. ID: " + id);

        } catch (SQLException e) {
            System.err.println("[BloodRequestDAOImpl] Error deleting request: " + e.getMessage());
            throw new DatabaseException("Database error occurred while deleting blood request ID: " + id, e);
        }
    }

    /**
     * Maps a database row from a ResultSet to a BloodRequest model instance.
     */
    private BloodRequest mapRowToRequest(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        int seekerId = rs.getInt("seeker_id");
        String patientName = rs.getString("patient_name");
        String bloodGroup = rs.getString("blood_group");
        String location = rs.getString("location");
        
        // Convert database strings to type-safe enums
        BloodRequest.UrgencyLevel urgency = BloodRequest.UrgencyLevel.valueOf(rs.getString("urgency_level"));
        BloodRequest.RequestStatus status = BloodRequest.RequestStatus.valueOf(rs.getString("status"));
        
        // Convert SQL Timestamp to LocalDateTime
        Timestamp ts = rs.getTimestamp("requested_at");
        LocalDateTime requestedAt = (ts != null) ? ts.toLocalDateTime() : null;

        // Convert SQL Date to LocalDate
        Date reqDateSql = rs.getDate("required_date");
        LocalDate requiredDate = (reqDateSql != null) ? reqDateSql.toLocalDate() : null;

        BloodRequest req = new BloodRequest(id, seekerId, patientName, bloodGroup, location, urgency, status, requestedAt, requiredDate);
        if (status == BloodRequest.RequestStatus.MATCHED || status == BloodRequest.RequestStatus.COMPLETED) {
            req.setAcceptedBy(getAcceptedDonorName(id));
        } else {
            req.setAcceptedBy("—");
        }
        return req;
    }

    private String getAcceptedDonorName(int bloodRequestId) {
        String sql = "SELECT d.full_name FROM donations dn JOIN donors d ON dn.donor_id = d.id WHERE dn.blood_request_id = ? AND dn.status = 'APPROVED'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, bloodRequestId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("full_name");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching accepted donor name: " + e.getMessage());
        }
        return "—";
    }
}
