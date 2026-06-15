package com.bloodlink.daoimpl;

import com.bloodlink.dao.DonationDAO;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.Donation;
import com.bloodlink.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete JDBC implementation of the DonationDAO interface.
 * Manages CRUD operations and historical queries on the 'donations' table.
 */
public class DonationDAOImpl implements DonationDAO {

    @Override
    public void save(Donation donation) {
        String sql = "INSERT INTO donations (donor_id, blood_request_id, donation_date, volume_ml, status) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, donation.getDonorId());

            // Handle nullable blood_request_id (for walk-in general donations)
            if (donation.getBloodRequestId() != null) {
                stmt.setInt(2, donation.getBloodRequestId());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }

            stmt.setDate(3, Date.valueOf(donation.getDonationDate()));
            stmt.setInt(4, donation.getVolumeMl());
            stmt.setString(5, donation.getStatus().name());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Saving donation event failed, no rows affected.");
            }

            // Sync database generated key back to model
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    donation.setId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Saving donation event failed, no ID obtained.");
                }
            }
            System.out.println("[DonationDAOImpl] Donation logged successfully. ID: " + donation.getId());

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error logging donation: " + e.getMessage());
            throw new DatabaseException("Database error occurred while logging donation event.", e);
        }
    }

    @Override
    public Donation findById(int id) {
        String sql = "SELECT id, donor_id, blood_request_id, donation_date, volume_ml, status FROM donations WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDonation(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error finding donation by ID: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving donation ID: " + id, e);
        }
    }

    @Override
    public List<Donation> findAll() {
        String sql = "SELECT id, donor_id, blood_request_id, donation_date, volume_ml, status FROM donations ORDER BY donation_date DESC";
        List<Donation> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToDonation(rs));
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error loading all donations: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving complete donation roster.", e);
        }
    }

    @Override
    public List<Donation> findByDonorId(int donorId) {
        String sql = "SELECT id, donor_id, blood_request_id, donation_date, volume_ml, status FROM donations WHERE donor_id = ? ORDER BY donation_date DESC";
        List<Donation> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, donorId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToDonation(rs));
                }
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error finding donations by donor: " + e.getMessage());
            throw new DatabaseException("Database error occurred while loading donations history for donor ID: " + donorId, e);
        }
    }

    @Override
    public List<Donation> findRecentDonations(int limit) {
        String sql = "SELECT id, donor_id, blood_request_id, donation_date, volume_ml, status FROM donations ORDER BY donation_date DESC LIMIT ?";
        List<Donation> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToDonation(rs));
                }
            }
            return list;

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error loading recent donations: " + e.getMessage());
            throw new DatabaseException("Database error occurred while loading recent donations feed.", e);
        }
    }

    @Override
    public void update(Donation donation) {
        String sql = "UPDATE donations SET donor_id = ?, blood_request_id = ?, donation_date = ?, volume_ml = ?, status = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, donation.getDonorId());

            if (donation.getBloodRequestId() != null) {
                stmt.setInt(2, donation.getBloodRequestId());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }

            stmt.setDate(3, Date.valueOf(donation.getDonationDate()));
            stmt.setInt(4, donation.getVolumeMl());
            stmt.setString(5, donation.getStatus().name());
            stmt.setInt(6, donation.getId());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Updating donation record failed, record not found.");
            }
            System.out.println("[DonationDAOImpl] Donation record updated successfully. ID: " + donation.getId());

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error updating donation: " + e.getMessage());
            throw new DatabaseException("Database error occurred while updating donation record ID: " + donation.getId(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM donations WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Deleting donation record failed, record not found.");
            }
            System.out.println("[DonationDAOImpl] Donation record deleted. ID: " + id);

        } catch (SQLException e) {
            System.err.println("[DonationDAOImpl] Error deleting donation: " + e.getMessage());
            throw new DatabaseException("Database error occurred while deleting donation record ID: " + id, e);
        }
    }

    /**
     * Maps a single database row from a ResultSet to a Donation model instance.
     */
    private Donation mapRowToDonation(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        int donorId = rs.getInt("donor_id");
        
        // Handle nullable database column blood_request_id
        int rId = rs.getInt("blood_request_id");
        Integer bloodRequestId = rs.wasNull() ? null : rId;

        // Convert SQL Date to LocalDate
        Date dateSql = rs.getDate("donation_date");
        LocalDate donationDate = (dateSql != null) ? dateSql.toLocalDate() : null;

        int volume = rs.getInt("volume_ml");
        Donation.DonationStatus status = Donation.DonationStatus.valueOf(rs.getString("status"));

        return new Donation(id, donorId, bloodRequestId, donationDate, volume, status);
    }
}
