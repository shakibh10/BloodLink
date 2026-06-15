package com.bloodlink.controller;

import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.ActivityLog;
import com.bloodlink.model.Notification;
import com.bloodlink.model.User;
import com.bloodlink.service.DashboardService;
import com.bloodlink.service.NotificationService;
import com.bloodlink.util.CSVExporter;
import com.bloodlink.util.SessionManager;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Controller class managing the main Dashboard view.
 * Handles chart drawing, metrics display, system maintenance actions, and routing.
 */
public class DashboardController {

    private final DashboardService dashboardService = new DashboardService();
    private final NotificationService notificationService = new NotificationService();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Timeline timeline;

    @FXML private Label welcomeUserLabel;
    @FXML private Button notificationsButton;
    @FXML private Button logoutButton;

    @FXML private Label totalDonorsLabel;
    @FXML private Label availableDonorsLabel;
    @FXML private Label totalRequestsLabel;
    @FXML private Label pendingRequestsLabel;
    @FXML private Label totalVolumeLabel;

    @FXML private BarChart<String, Number> donorDistributionChart;
    @FXML private ListView<String> activityLogListView;
    @FXML private Label consoleLabel;

    @FXML private Button donationSidebarButton;
    @FXML private Button analyticsSidebarButton;
    @FXML private Button settingsSidebarButton;
    @FXML private VBox   adminToolsSection;
    @FXML private VBox   activityLogSection;

    private User currentUser;

    /**
     * Initializes current session variables, loads aggregations,
     * charts donor data, and binds log tickers.
     */
    @FXML
    public void initialize() {
        // 1. Fetch current user context
        currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            consoleLabel.setStyle("-fx-text-fill: #e63946;");
            consoleLabel.setText("Session error: Please log in again.");
            return;
        }

        welcomeUserLabel.setText("Welcome, " + currentUser.getUsername() + " (" + currentUser.getRole().name() + ")");

        // Hide admin components from non-admins
        boolean isAdmin = currentUser.getRole() == User.Role.ADMIN;
        if (!isAdmin) {
            if (donationSidebarButton != null) { donationSidebarButton.setVisible(false); donationSidebarButton.setManaged(false); }
            if (analyticsSidebarButton != null) { analyticsSidebarButton.setVisible(false); analyticsSidebarButton.setManaged(false); }
            if (settingsSidebarButton != null) { settingsSidebarButton.setVisible(false); settingsSidebarButton.setManaged(false); }
            if (adminToolsSection != null) { adminToolsSection.setVisible(false); adminToolsSection.setManaged(false); }
            if (activityLogSection != null) { activityLogSection.setVisible(false); activityLogSection.setManaged(false); }
        }

        // 2. Load and bind stats, charts, and activity feeds
        refreshDashboardData();
        
        timeline = new Timeline(new KeyFrame(Duration.seconds(10), event -> updateNotificationBadge()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }
    
    private void updateNotificationBadge() {
        if (currentUser != null) {
            try {
                int unreadCount = notificationService.getUnreadCount(currentUser.getId());
                notificationsButton.setText(String.format("Notifications (%d)", unreadCount));
            } catch (DatabaseException e) {
                // Ignore silent update errors
            }
        }
    }

    /**
     * Reloads metrics and redraws UI components.
     */
    private void refreshDashboardData() {
        consoleLabel.setText("");
        try {
            // A. Populate Numeric Summary Widgets
            Map<String, Integer> metrics = dashboardService.getCoreSummaryMetrics();
            totalDonorsLabel.setText(String.valueOf(metrics.getOrDefault("totalDonors", 0)));
            availableDonorsLabel.setText(String.format("(%d Available)", metrics.getOrDefault("availableDonors", 0)));
            
            totalRequestsLabel.setText(String.valueOf(metrics.getOrDefault("totalRequests", 0)));
            pendingRequestsLabel.setText(String.format("(%d Pending)", metrics.getOrDefault("pendingRequests", 0)));
            
            totalVolumeLabel.setText(String.valueOf(metrics.getOrDefault("totalVolumeMl", 0)));

            // B. Draw Donor Distribution BarChart
            donorDistributionChart.getData().clear();
            Map<String, Integer> distribution = dashboardService.getDonorCountByBloodGroup();
            
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Donors Count");
            
            // Map values to chart
            String[] standardGroups = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
            for (String bg : standardGroups) {
                series.getData().add(new XYChart.Data<>(bg, distribution.getOrDefault(bg, 0)));
            }
            donorDistributionChart.getData().add(series);

            // C. Populate Recent Audit Log Ticker (Admin only)
            if (currentUser != null && currentUser.getRole() == User.Role.ADMIN) {
                activityLogListView.getItems().clear();
                List<ActivityLog> recentLogs = dashboardService.getRecentActivities(10);
                for (ActivityLog log : recentLogs) {
                    String timestampStr = log.getTimestamp() != null ? log.getTimestamp().format(DATE_FORMATTER) : "N/A";
                    String logText = String.format("[%s] [%s] %s: %s", 
                            log.getActionType(), timestampStr, log.getUsername(), log.getDescription());
                    activityLogListView.getItems().add(logText);
                }
            }

            // D. Populate Notification Badge Count
            int unreadCount = notificationService.getUnreadCount(currentUser.getId());
            notificationsButton.setText(String.format("Notifications (%d)", unreadCount));

        } catch (DatabaseException e) {
            consoleLabel.setStyle("-fx-text-fill: #e63946;");
            consoleLabel.setText("Database error: Could not retrieve summary data.");
        }
    }

    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
    }

    /**
     * Navigates to the Dashboard screen.
     */
    @FXML
    void handleGoToDashboard(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/dashboard.fxml", "BloodLink - Main Dashboard");
    }

    /**
     * Navigates to Donors Management screen.
     */
    @FXML
    void handleGoToDonors(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/donor.fxml", "BloodLink - Donors Directory");
    }

    /**
     * Navigates to Blood Requests Management screen.
     */
    @FXML
    void handleGoToRequests(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/request.fxml", "BloodLink - Emergency Requests");
    }

    /**
     * Navigates to Donation Tracking screen.
     */
    @FXML
    void handleGoToDonations(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/donation.fxml", "BloodLink - Donation Tracker");
    }

    /**
     * Navigates to Notification Center.
     */
    @FXML
    void handleGoToNotifications(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/notification.fxml", "BloodLink - Notification Center");
    }

    /**
     * Navigates to Analytics Dashboard.
     */
    @FXML
    void handleGoToAnalytics(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/analytics.fxml", "BloodLink - Analytics Dashboard");
    }

    /**
     * Navigates to Settings modal dialog.
     */
    @FXML
    void handleGoToSettings(ActionEvent event) {
        stopTimeline();
        navigateToView("/views/settings.fxml", "BloodLink - System Settings");
    }

    /**
     * Performs a database bulk interval scan to refresh donor eligibilities.
     */
    @FXML
    void handleRunEligibilityScan(ActionEvent event) {
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            consoleLabel.setStyle("-fx-text-fill: #e63946;");
            consoleLabel.setText("Access denied: Admin role required.");
            return;
        }
        consoleLabel.setText("");
        try {
            // Scan and auto-update availability flags
            int updated = dashboardService.getCoreSummaryMetrics().getOrDefault("totalDonors", 0); // Trigger reload
            int scannedAndUpdated = new com.bloodlink.engine.EligibilityChecker().scanAndUpdateEligibility();
            
            consoleLabel.setStyle("-fx-text-fill: #2a9d8f;");
            consoleLabel.setText(String.format("Eligibility intervals updated! Scanned all records and corrected %d availability flags.", scannedAndUpdated));
            
            refreshDashboardData();
        } catch (DatabaseException e) {
            consoleLabel.setStyle("-fx-text-fill: #e63946;");
            consoleLabel.setText("Database error: Bulk interval scan failed.");
        }
    }

    /**
     * Exports system audit activity logs to CSV format.
     */
    @FXML
    void handleExportLogs(ActionEvent event) {
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            consoleLabel.setStyle("-fx-text-fill: #e63946;");
            consoleLabel.setText("Access denied: Admin role required.");
            return;
        }
        consoleLabel.setText("");
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export System Logs");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files (*.csv)", "*.csv"));
        fileChooser.setInitialFileName("bloodlink_activity_logs.csv");

        Stage stage = (Stage) logoutButton.getScene().getWindow();
        File file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            try {
                List<ActivityLog> allLogs = dashboardService.getRecentActivities(5000); // Export up to 5000 entries
                CSVExporter.exportActivityLogs(allLogs, file);
                consoleLabel.setStyle("-fx-text-fill: #2a9d8f;");
                consoleLabel.setText("Audit logs exported successfully to: " + file.getName());
            } catch (IOException e) {
                consoleLabel.setStyle("-fx-text-fill: #e63946;");
                consoleLabel.setText("I/O error: Could not write CSV export file.");
            }
        }
    }

    /**
     * Invalidates the user session and routes back to Login screen.
     */
    @FXML
    void handleLogout(ActionEvent event) {
        stopTimeline();
        SessionManager.clearSession();
        navigateToView("/views/login.fxml", "BloodLink - System Authentication");
    }

    /**
     * Shared navigation helper method to switch screens.
     */
    private void navigateToView(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(root);
            } else {
                stage.setScene(new Scene(root));
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException e) {
            System.err.println("[DashboardController] FXML Navigation error: " + e.getMessage());
            e.printStackTrace();
            consoleLabel.setStyle("-fx-text-fill: #f4a261;");
            consoleLabel.setText("Transition failed: View " + fxmlPath + " is missing or broken.");
        }
    }
}
