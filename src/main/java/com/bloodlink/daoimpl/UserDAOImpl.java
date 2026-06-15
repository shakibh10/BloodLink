package com.bloodlink.daoimpl;

import com.bloodlink.dao.UserDAO;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.User;
import com.bloodlink.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * Concrete JDBC implementation of the UserDAO interface.
 * Implements CRUD operations using PreparedStatements and translates SQLExceptions.
 */
public class UserDAOImpl implements UserDAO {

    @Override
    public void save(User user) {
        String sql = "INSERT INTO users (username, password_hash, role, email) VALUES (?, ?, ?, ?)";
        
        // Use try-with-resources to automatically manage and close database resources
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPasswordHash());
            stmt.setString(3, user.getRole().name()); // Map Java enum name directly to SQL enum string
            stmt.setString(4, user.getEmail());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Saving user failed, no rows affected.");
            }
            
            // Extract and set the auto-generated database ID
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    user.setId(generatedKeys.getInt(1));
                } else {
                    throw new DatabaseException("Saving user failed, no ID obtained.");
                }
            }
            System.out.println("[UserDAOImpl] User saved successfully. Generated ID: " + user.getId());

        } catch (SQLException e) {
            System.err.println("[UserDAOImpl] Error saving user: " + e.getMessage());
            throw new DatabaseException("Database error occurred while creating user: " + user.getUsername(), e);
        }
    }

    @Override
    public User findById(int id) {
        String sql = "SELECT id, username, password_hash, role, email, created_at FROM users WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
            return null; // Return null if user does not exist

        } catch (SQLException e) {
            System.err.println("[UserDAOImpl] Error finding user by ID: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving user by ID: " + id, e);
        }
    }

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, role, email, created_at FROM users WHERE username = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            System.err.println("[UserDAOImpl] Error finding user by username: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving user by username: " + username, e);
        }
    }

    @Override
    public User findByEmail(String email) {
        String sql = "SELECT id, username, password_hash, role, email, created_at FROM users WHERE email = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            System.err.println("[UserDAOImpl] Error finding user by email: " + e.getMessage());
            throw new DatabaseException("Database error occurred while retrieving user by email: " + email, e);
        }
    }

    @Override
    public void update(User user) {
        String sql = "UPDATE users SET username = ?, password_hash = ?, role = ?, email = ? WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPasswordHash());
            stmt.setString(3, user.getRole().name());
            stmt.setString(4, user.getEmail());
            stmt.setInt(5, user.getId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Updating user failed, user not found.");
            }
            System.out.println("[UserDAOImpl] User updated successfully. ID: " + user.getId());

        } catch (SQLException e) {
            System.err.println("[UserDAOImpl] Error updating user: " + e.getMessage());
            throw new DatabaseException("Database error occurred while updating user: " + user.getUsername(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM users WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("Deleting user failed, user not found.");
            }
            System.out.println("[UserDAOImpl] User deleted successfully. ID: " + id);

        } catch (SQLException e) {
            System.err.println("[UserDAOImpl] Error deleting user: " + e.getMessage());
            throw new DatabaseException("Database error occurred while deleting user ID: " + id, e);
        }
    }

    /**
     * Helper method to map a single database row to a User model.
     * 
     * @param rs ResultSet positioned at a valid row
     * @return User model instance
     * @throws SQLException if mapping fields fails
     */
    private User mapRowToUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String username = rs.getString("username");
        String passwordHash = rs.getString("password_hash");
        
        // Map database string to Java enum
        User.Role role = User.Role.valueOf(rs.getString("role"));
        
        String email = rs.getString("email");
        
        // Convert SQL Timestamp to Java 8 LocalDateTime
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime createdAt = (ts != null) ? ts.toLocalDateTime() : null;

        return new User(id, username, passwordHash, role, email, createdAt);
    }
}
