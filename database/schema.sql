-- Create the Database
CREATE DATABASE IF NOT EXISTS bloodlink;
USE bloodlink;

-- Drop Tables if they exist (in reverse dependency order to avoid constraint errors)
DROP TABLE IF EXISTS activity_logs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS donations;
DROP TABLE IF EXISTS blood_requests;
DROP TABLE IF EXISTS donors;
DROP TABLE IF EXISTS users;

-- 1. Users Table (Core authentication and profile setup)
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(64) NOT NULL, -- Holds SHA-256 hash (hex representation is 64 chars)
    role ENUM('ADMIN', 'DONOR', 'SEEKER') NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Donors Table (Holds medical and availability details for donor accounts)
CREATE TABLE donors (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNIQUE,                 -- Can be NULL if donor details are managed without a user login
    full_name VARCHAR(100) NOT NULL,
    blood_group VARCHAR(5) NOT NULL,    -- A+, A-, B+, B-, AB+, AB-, O+, O-
    location VARCHAR(100) NOT NULL,     -- City or Area
    phone VARCHAR(20) NOT NULL,
    availability_status BOOLEAN DEFAULT TRUE,
    last_donation_date DATE DEFAULT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- Indexing blood_group and location for matching engine performance
CREATE INDEX idx_donor_matching ON donors(blood_group, location, availability_status);

-- 3. Blood Requests Table (Urgent and general requests made by Seekers or Admins)
CREATE TABLE blood_requests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    seeker_id INT NOT NULL,             -- User requesting the blood
    patient_name VARCHAR(100) NOT NULL,
    blood_group VARCHAR(5) NOT NULL,
    location VARCHAR(100) NOT NULL,
    urgency_level ENUM('NORMAL', 'URGENT', 'CRITICAL') NOT NULL DEFAULT 'NORMAL',
    status ENUM('PENDING', 'MATCHED', 'COMPLETED', 'CANCELLED') DEFAULT 'PENDING',
    requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    required_date DATE NOT NULL,
    FOREIGN KEY (seeker_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Index for searching open requests
CREATE INDEX idx_request_search ON blood_requests(blood_group, location, status);

-- 4. Donations Table (Logs specific donation events)
CREATE TABLE donations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    donor_id INT NOT NULL,
    blood_request_id INT DEFAULT NULL, -- Optional linking to a specific request
    donation_date DATE NOT NULL,
    volume_ml INT NOT NULL DEFAULT 450,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') DEFAULT 'APPROVED',
    FOREIGN KEY (donor_id) REFERENCES donors(id) ON DELETE CASCADE,
    FOREIGN KEY (blood_request_id) REFERENCES blood_requests(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 5. Notifications Table (Tracks internal notification items)
CREATE TABLE notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL,         -- 'EMERGENCY', 'ELIGIBILITY', 'SYSTEM'
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_user_notification ON notifications(user_id, is_read);

-- 6. Activity Logs Table (System audit trails)
CREATE TABLE activity_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    action_type VARCHAR(50) NOT NULL,  -- 'LOGIN', 'REGISTER', 'DONATION_RECORD', etc.
    description TEXT NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
