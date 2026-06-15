package com.bloodlink.daoimpl;

import com.bloodlink.dao.DonorDAO;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.Donor;
import com.bloodlink.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete JDBC implementation of the DonorDAO interface.
 * Manages donor persistence operations with prepared statements and dynamic filters.
 */
public class DonorDAOImpl implements DonorDAO {

    @Override
    public void save(Donor donor) {
        String sql = "INSERT INTO donors (user_id, full_name, blood_group, location, phone, availability_status, last_donation_date, profile_picture_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            // Handle nullable userId
            if (donor.getUserId() != null) {
                stmt.setInt(1, donor.getUserId());
            } else {
                stmt.setNull(1, Types.INTEGER);
            }

            stmt.setString(2, donor.getFullName());
            stmt.setString(3, donor.getBloodGroup());
            stmt.setString(4, donor.getLocation());
            stmt.setString(5, donor.getPhone());
            stmt.setBoolean(6, donor.isAvailabilityStatus());

            // Handle nullable lastDonationDate
            if (donor.getLastDonationDate() != null) {
                stmt.setDate(7, Date.valueOf(donor.getLastDonationDate()));
            } else {
                stmt.setNull(7, Types.DATE);
            }

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Saving donor failed, no rows affected.");
            }

            // Sync database generated key back to model
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    donor.setId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Saving donor failed, no ID obtained.");
                }
            }
            System.out.println("[DonorDAOImpl] Donor saved successfully. ID: " + donor.getId());

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error saving donor: " + e.getMessage());
            throw new DatabaseException("Database error occurred while creating donor record: " + donor.getFullName(), e);
        }
    }

    @Override
    public Donor findById(int id) {
        String sql = "SELECT id, user_id, full_name, blood_group, location, phone, availability_status, last_donation_date, profile_picture_path FROM donors WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDonor(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error finding donor by ID: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving donor ID: " + id, e);
        }
    }

    @Override
    public Donor findByUserId(int userId) {
        String sql = "SELECT id, user_id, full_name, blood_group, location, phone, availability_status, last_donation_date, profile_picture_path FROM donors WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDonor(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error finding donor by User ID: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving donor profile for user ID: " + userId, e);
        }
    }

    @Override
    public List<Donor> findAll() {
        String sql = "SELECT id, user_id, full_name, blood_group, location, phone, availability_status, last_donation_date, profile_picture_path FROM donors";
        List<Donor> donors = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                donors.add(mapRowToDonor(rs));
            }
            return donors;

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error retrieving all donors: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving donor roster.", e);
        }
    }

    @Override
    public List<Donor> findByBloodGroup(String bloodGroup) {
        String sql = "SELECT id, user_id, full_name, blood_group, location, phone, availability_status, last_donation_date, profile_picture_path FROM donors WHERE blood_group = ?";
        List<Donor> donors = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, bloodGroup);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    donors.add(mapRowToDonor(rs));
                }
            }
            return donors;

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error retrieving donors by blood group: " + e.getMessage());
            throw new DatabaseException("Database error occurred while filtering donors by blood group: " + bloodGroup, e);
        }
    }

    @Override
    public List<Donor> searchDonors(String bloodGroup, String location, Boolean availability) {
        StringBuilder sql = new StringBuilder(
            "SELECT id, user_id, full_name, blood_group, location, phone, availability_status, last_donation_date FROM donors WHERE 1=1"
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
        if (availability != null) {
            sql.append(" AND availability_status = ?");
            params.add(availability);
        }

        List<Donor> matchingDonors = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            // Bind accumulated parameters
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof String) {
                    stmt.setString(i + 1, (String) param);
                } else if (param instanceof Boolean) {
                    stmt.setBoolean(i + 1, (Boolean) param);
                }
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    matchingDonors.add(mapRowToDonor(rs));
                }
            }
            return matchingDonors;

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error during advanced search: " + e.getMessage());
            throw new DatabaseException("Database error occurred during advanced donor search.", e);
        }
    }

    @Override
    public void update(Donor donor) {
        String sql = "UPDATE donors SET user_id = ?, full_name = ?, blood_group = ?, location = ?, phone = ?, availability_status = ?, last_donation_date = ?, profile_picture_path = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Handle nullable userId
            if (donor.getUserId() != null) {
                stmt.setInt(1, donor.getUserId());
            } else {
                stmt.setNull(1, Types.INTEGER);
            }

            stmt.setString(2, donor.getFullName());
            stmt.setString(3, donor.getBloodGroup());
            stmt.setString(4, donor.getLocation());
            stmt.setString(5, donor.getPhone());
            stmt.setBoolean(6, donor.isAvailabilityStatus());

            // Handle nullable lastDonationDate
            if (donor.getLastDonationDate() != null) {
                stmt.setDate(7, Date.valueOf(donor.getLastDonationDate()));
            } else {
                stmt.setNull(7, Types.DATE);
            }
            stmt.setString(8, donor.getProfilePicturePath());
            stmt.setInt(9, donor.getId());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Updating donor failed, record not found.");
            }
            System.out.println("[DonorDAOImpl] Donor updated successfully. ID: " + donor.getId());

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error updating donor: " + e.getMessage());
            throw new DatabaseException("Database error occurred while updating donor record ID: " + donor.getId(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM donors WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Deleting donor failed, record not found.");
            }
            System.out.println("[DonorDAOImpl] Donor deleted successfully. ID: " + id);

        } catch (SQLException e) {
            System.err.println("[DonorDAOImpl] Error deleting donor: " + e.getMessage());
            throw new DatabaseException("Database error occurred while deleting donor record ID: " + id, e);
        }
    }

    /**
     * Maps a single row from a ResultSet to a Donor model instance.
     */
    private Donor mapRowToDonor(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        int uId = rs.getInt("user_id");
        Integer userId = rs.wasNull() ? null : uId;
        String fullName          = rs.getString("full_name");
        String bloodGroup        = rs.getString("blood_group");
        String location          = rs.getString("location");
        String phone             = rs.getString("phone");
        boolean availabilityStatus = rs.getBoolean("availability_status");
        Date lastDonationSql     = rs.getDate("last_donation_date");
        LocalDate lastDonationDate = (lastDonationSql != null) ? lastDonationSql.toLocalDate() : null;
        String profilePicturePath  = rs.getString("profile_picture_path");
        return new Donor(id, userId, fullName, bloodGroup, location, phone, availabilityStatus, lastDonationDate, profilePicturePath);
    }
}
