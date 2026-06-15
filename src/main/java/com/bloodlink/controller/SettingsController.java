package com.bloodlink.controller;

import com.bloodlink.model.User;
import com.bloodlink.util.ConfigManager;
import com.bloodlink.util.DBConnection;
import com.bloodlink.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

public class SettingsController {

    // System rules fields (all users)
    @FXML private TextField intervalDaysField;
    @FXML private Label     statusLabel;

    // DB config fields (admin only)
    @FXML private VBox          dbConfigSection;
    @FXML private TextField     dbUrlField;
    @FXML private TextField     dbUsernameField;
    @FXML private PasswordField dbPasswordField;
    @FXML private Label         dbStatusLabel;

    // Header
    @FXML private Label  welcomeUserLabel;
    @FXML private Button logoutButton;

    @FXML
    public void initialize() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            javafx.application.Platform.runLater(() -> {
                try {
                    Parent root = FXMLLoader.load(getClass().getResource("/views/dashboard.fxml"));
                    Stage stage = (Stage) welcomeUserLabel.getScene().getWindow();
                    if (stage != null) {
                        Scene scene = stage.getScene();
                        if (scene != null) {
                            scene.setRoot(root);
                        } else {
                            stage.setScene(new Scene(root));
                        }
                        stage.setTitle("BloodLink - Dashboard");
                        stage.show();
                    }
                } catch (IOException ex) {
                    System.err.println("Redirect failed: " + ex.getMessage());
                }
            });
            return;
        }

        if (currentUser != null) {
            welcomeUserLabel.setText("Welcome, " + currentUser.getUsername()
                    + " (" + currentUser.getRole().name() + ")");
        }

        // Load donation interval – visible to everyone
        intervalDaysField.setText(String.valueOf(ConfigManager.getDonationIntervalDays()));

        // DB Config section: ADMIN only
        boolean isAdmin = (currentUser != null)
                && currentUser.getRole().name().equalsIgnoreCase("ADMIN");

        dbConfigSection.setVisible(isAdmin);
        dbConfigSection.setManaged(isAdmin); // collapse space when hidden

        if (isAdmin) {
            dbUrlField.setText(ConfigManager.getProperty("db.url"));
            dbUsernameField.setText(ConfigManager.getProperty("db.username"));
            dbPasswordField.setText(ConfigManager.getProperty("db.password"));
        }
    }

    /** Save donation interval (all users) */
    @FXML
    void handleSaveSettings(ActionEvent event) {
        statusLabel.setText("");
        try {
            int interval = Integer.parseInt(intervalDaysField.getText().trim());

            if (interval <= 0) {
                statusLabel.setStyle("-fx-text-fill: #e63946;");
                statusLabel.setText("Interval must be greater than 0.");
                return;
            }

            ConfigManager.setProperty("system.donation.interval", String.valueOf(interval));
            ConfigManager.saveProperties();

            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("✔ Settings saved successfully.");

        } catch (NumberFormatException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Invalid value. Please enter a valid number.");
        } catch (Exception e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Failed to save settings: " + e.getMessage());
        }
    }

    /** Save DB configuration (admin only) */
    @FXML
    void handleSaveDbConfig(ActionEvent event) {
        dbStatusLabel.setText("");
        try {
            String url      = dbUrlField.getText().trim();
            String username = dbUsernameField.getText().trim();
            String password = dbPasswordField.getText();

            if (url.isEmpty() || username.isEmpty()) {
                dbStatusLabel.setStyle("-fx-text-fill: #e63946;");
                dbStatusLabel.setText("URL and Username cannot be empty.");
                return;
            }

            ConfigManager.setProperty("db.url",      url);
            ConfigManager.setProperty("db.username", username);
            ConfigManager.setProperty("db.password", password);
            ConfigManager.saveProperties();

            // Reload DB connection with new params
            DBConnection.reloadConnectionParameters();

            dbStatusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            dbStatusLabel.setText("✔ Database config saved and connection reloaded.");

        } catch (Exception e) {
            dbStatusLabel.setStyle("-fx-text-fill: #e63946;");
            dbStatusLabel.setText("Failed to save DB config: " + e.getMessage());
        }
    }

    // Navigation
    @FXML void handleGoToDashboard(ActionEvent event)    { navigateToView("/views/dashboard.fxml",    "BloodLink - Dashboard",         event); }
    @FXML void handleGoToDonors(ActionEvent event)       { navigateToView("/views/donor.fxml",         "BloodLink - Donors Directory",  event); }
    @FXML void handleGoToRequests(ActionEvent event)     { navigateToView("/views/request.fxml",       "BloodLink - Emergency Requests",event); }
    @FXML void handleGoToDonations(ActionEvent event)    { navigateToView("/views/donation.fxml",      "BloodLink - Donation Tracker",  event); }
    @FXML void handleGoToNotifications(ActionEvent event){ navigateToView("/views/notification.fxml",  "BloodLink - Notifications",     event); }
    @FXML void handleGoToAnalytics(ActionEvent event)    { navigateToView("/views/analytics.fxml",     "BloodLink - Analytics",         event); }
    @FXML void handleGoToSettings(ActionEvent event)     { /* already here */ }

    @FXML
    void handleLogout(ActionEvent event) {
        SessionManager.clearSession();
        navigateToView("/views/login.fxml", "BloodLink - System Authentication", event);
    }

    private void navigateToView(String fxmlPath, String title, ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(root);
            } else {
                stage.setScene(new Scene(root));
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Navigation error: Cannot open " + fxmlPath);
        }
    }
}
