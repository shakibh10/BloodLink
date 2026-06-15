package com.bloodlink.controller;

import com.bloodlink.exception.DatabaseException;
import com.bloodlink.model.Notification;
import com.bloodlink.model.User;
import com.bloodlink.model.Donation;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.model.Donor;
import com.bloodlink.service.NotificationService;
import com.bloodlink.service.DonationService;
import com.bloodlink.service.DonorService;
import com.bloodlink.service.RequestService;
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
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class NotificationController {

    private final NotificationService notificationService = new NotificationService();
    private final DonationService donationService = new DonationService();
    private final DonorService donorService = new DonorService();
    private final RequestService requestService = new RequestService();
    private final ObservableList<Notification> observableList = FXCollections.observableArrayList();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private Button backButton;
    @FXML private Label unreadBadgeLabel;
    @FXML private Label statusLabel;
    @FXML private ListView<Notification> notificationListView;
    @FXML private Button markReadButton;
    @FXML private Button refreshButton;
    @FXML private Button deleteButton;



    private User currentUser;
    private Timeline timeline;

    @FXML
    public void initialize() {
        currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("System error: No active user session detected.");
            return;
        }

        notificationListView.setCellFactory(listView -> new ListCell<Notification>() {
            @Override
            protected void updateItem(Notification item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    VBox root = new VBox(8);
                    root.setStyle("-fx-padding: 12; -fx-background-radius: 8;");

                    String formattedTime = item.getCreatedAt() != null ? item.getCreatedAt().format(DATE_FORMATTER) : "N/A";
                    Label titleLabel = new Label("[" + item.getType() + "] " + item.getTitle() + " (" + formattedTime + ")");
                    titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

                    Label messageLabel = new Label(item.getMessage());
                    messageLabel.setWrapText(true);
                    messageLabel.setStyle("-fx-font-size: 13px;");

                    if (!item.isRead()) {
                        titleLabel.setStyle("-fx-text-fill: #f4a261; -fx-font-weight: bold; -fx-font-size: 13px;");
                        messageLabel.setStyle("-fx-text-fill: #f1faee; -fx-font-size: 13px;");
                        root.setStyle("-fx-background-color: #3d3d4f; -fx-padding: 12; -fx-background-radius: 8; -fx-border-color: #f4a261; -fx-border-width: 1; -fx-border-radius: 8;");
                    } else {
                        titleLabel.setStyle("-fx-text-fill: #a8dadc; -fx-font-weight: normal; -fx-font-size: 13px;");
                        messageLabel.setStyle("-fx-text-fill: #8d99ae; -fx-font-size: 13px;");
                        root.setStyle("-fx-background-color: #2d2d3a; -fx-padding: 12; -fx-background-radius: 8;");
                    }

                    root.getChildren().addAll(titleLabel, messageLabel);

                    if (currentUser.getRole() == User.Role.DONOR && "New Donation Request".equalsIgnoreCase(item.getTitle())) {
                        Donation d = findMatchingDonation(item);
                        if (d != null) {
                            if (d.getStatus() == Donation.DonationStatus.PENDING) {
                                HBox btnBox = new HBox(10);
                                btnBox.setStyle("-fx-padding: 5 0 0 0;");

                                Button acceptBtn = new Button("✓ Accept Request");
                                acceptBtn.setStyle("-fx-background-color: #2a9d8f; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 4; -fx-padding: 6 12;");
                                acceptBtn.setOnAction(evt -> handleAcceptDonationObject(d, item));

                                Button rejectBtn = new Button("✗ Reject Request");
                                rejectBtn.setStyle("-fx-background-color: #e63946; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 4; -fx-padding: 6 12;");
                                rejectBtn.setOnAction(evt -> handleRejectDonationObject(d, item));

                                btnBox.getChildren().addAll(acceptBtn, rejectBtn);
                                root.getChildren().add(btnBox);
                            } else if (d.getStatus() == Donation.DonationStatus.APPROVED) {
                                Label approvedLabel = new Label("✓ Request Accepted");
                                approvedLabel.setStyle("-fx-text-fill: #2a9d8f; -fx-font-weight: bold; -fx-padding: 5 0 0 0; -fx-font-size: 13px;");
                                root.getChildren().add(approvedLabel);
                            } else if (d.getStatus() == Donation.DonationStatus.REJECTED) {
                                Label rejectedLabel = new Label("✗ Request Rejected");
                                rejectedLabel.setStyle("-fx-text-fill: #e63946; -fx-font-weight: bold; -fx-padding: 5 0 0 0; -fx-font-size: 13px;");
                                root.getChildren().add(rejectedLabel);
                            }
                        }
                    }

                    setStyle("-fx-background-color: transparent; -fx-padding: 6 0 6 0;");
                    setGraphic(root);
                    setText(null);
                }
            }
        });

        notificationListView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean noneSelected = (newSel == null);
            markReadButton.setDisable(noneSelected || newSel.isRead());
            deleteButton.setDisable(noneSelected);
        });

        markReadButton.setDisable(true);
        deleteButton.setDisable(true);

        refreshNotificationFeed();

        // Real-time refresh every 10 seconds
        timeline = new Timeline(new KeyFrame(Duration.seconds(10), event -> refreshNotificationFeed()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    @FXML
    void handleMarkSelectedAsRead(ActionEvent event) {
        Notification selected = notificationListView.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isRead()) return;
        statusLabel.setText("");

        try {
            notificationService.markNotificationAsRead(selected.getNotificationId());
            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("Notification marked as read.");
            refreshNotificationFeed();
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Database error: Could not update notification read state.");
        }
    }

    @FXML
    void handleRefresh(ActionEvent event) {
        refreshNotificationFeed();
        statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
        statusLabel.setText("Feed refreshed.");
    }

    @FXML
    void handleDeleteNotification(ActionEvent event) {
        Notification selected = notificationListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        statusLabel.setText("");

        try {
            notificationService.deleteNotification(selected.getNotificationId());
            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("Notification deleted successfully.");
            refreshNotificationFeed();
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Database error: Could not delete notification record.");
        }
    }

    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
    }

    @FXML void handleGoToDashboard(ActionEvent event) { stopTimeline(); navigateToView("/views/dashboard.fxml", "BloodLink - Main Dashboard"); }
    @FXML void handleGoToDonors(ActionEvent event) { stopTimeline(); navigateToView("/views/donor.fxml", "BloodLink - Donors Directory"); }
    @FXML void handleGoToRequests(ActionEvent event) { stopTimeline(); navigateToView("/views/request.fxml", "BloodLink - Emergency Requests"); }
    @FXML void handleGoToDonations(ActionEvent event) { stopTimeline(); navigateToView("/views/donation.fxml", "BloodLink - Donation Tracker"); }
    @FXML void handleGoToNotifications(ActionEvent event) { stopTimeline(); navigateToView("/views/notification.fxml", "BloodLink - Notification Center"); }
    @FXML void handleGoToAnalytics(ActionEvent event) { stopTimeline(); navigateToView("/views/analytics.fxml", "BloodLink - Analytics Dashboard"); }
    @FXML void handleGoToSettings(ActionEvent event) { stopTimeline(); navigateToView("/views/settings.fxml", "BloodLink - System Settings"); }
    @FXML void handleLogout(ActionEvent event) { 
        stopTimeline();
        SessionManager.clearSession(); 
        navigateToView("/views/login.fxml", "BloodLink - System Authentication"); 
    }
    
    private void navigateToView(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) statusLabel.getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(root);
            } else {
                stage.setScene(new Scene(root));
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException e) {
            statusLabel.setText("Navigation failed to " + fxmlPath);
        }
    }

    private void refreshNotificationFeed() {
        if (currentUser == null) return;

        try {
            List<Notification> userAlerts = notificationService.getUserNotifications(currentUser.getId());
            
            // Keep selection state if possible
            Notification selected = notificationListView.getSelectionModel().getSelectedItem();
            observableList.setAll(userAlerts);
            notificationListView.setItems(observableList);
            
            if (selected != null) {
                for (Notification n : observableList) {
                    if (n.getNotificationId() == selected.getNotificationId()) {
                        notificationListView.getSelectionModel().select(n);
                        break;
                    }
                }
            }

            int unreadCount = notificationService.getUnreadCount(currentUser.getId());
            unreadBadgeLabel.setText(unreadCount + " Unread Alerts");



        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Error loading notification feeds.");
        }
    }

    private Donation findMatchingDonation(Notification item) {
        if (!"New Donation Request".equalsIgnoreCase(item.getTitle())) {
            return null;
        }
        String msg = item.getMessage();
        String patientName = "";
        int idx = msg.indexOf("- Patient Name: ");
        if (idx != -1) {
            int end = msg.indexOf("\n", idx);
            if (end != -1) {
                patientName = msg.substring(idx + 16, end).trim();
            }
        }
        String reqDateStr = "";
        idx = msg.indexOf("- Required Date: ");
        if (idx != -1) {
            int end = msg.indexOf("\n", idx);
            if (end == -1) {
                reqDateStr = msg.substring(idx + 17).trim();
            } else {
                reqDateStr = msg.substring(idx + 17, end).trim();
            }
        }
        
        if (patientName.isEmpty() || reqDateStr.isEmpty()) {
            return null;
        }
        
        try {
            Donor donor = donorService.getDonorByUserId(currentUser.getId());
            if (donor != null) {
                List<Donation> donations = donationService.getDonationsByDonor(donor.getId());
                for (Donation d : donations) {
                    BloodRequest req = requestService.getRequestById(d.getBloodRequestId());
                    if (req != null && req.getPatientName().equalsIgnoreCase(patientName) && req.getRequiredDate().toString().equals(reqDateStr)) {
                        return d;
                    }
                }
            }
        } catch (Exception ignore) {}
        return null;
    }

    private void handleAcceptDonationObject(Donation donation, Notification notificationItem) {
        try {
            BloodRequest request = requestService.getRequestById(donation.getBloodRequestId());
            if (request == null) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText("Accept Request Failed");
                alert.setContentText("Associated blood request was not found.");
                alert.showAndWait();
                return;
            }

            // 1. Approve pending donation
            donationService.approvePendingDonation(donation.getId());

            // 2. Update blood request status to MATCHED
            request.setStatus(BloodRequest.RequestStatus.MATCHED);
            requestService.updateRequest(request);

            // 3. Notify seeker
            Donor donor = donorService.getDonorByUserId(currentUser.getId());
            String donorName = donor != null ? donor.getFullName() : currentUser.getUsername();
            
            String donorInfo = String.format(
                "Good news! Request accepted by %s for patient %s on %s.\n\n" +
                "Donor Contact Details:\n" +
                "- Name: %s\n" +
                "- Blood Group: %s\n" +
                "- Phone: %s\n" +
                "- Location: %s",
                donorName, request.getPatientName(), request.getRequiredDate(),
                donor != null ? donor.getFullName() : "N/A",
                donor != null ? donor.getBloodGroup() : "N/A",
                donor != null ? donor.getPhone() : "N/A",
                donor != null ? donor.getLocation() : "N/A"
            );

            // Seeker notification title: "Request accepted by [Donor Name]"
            notificationService.createNotification(
                request.getSeekerId(),
                "Request accepted by " + donorName,
                donorInfo,
                "SYSTEM"
            );

            // Mark the donor's donation request notification as read
            notificationService.markNotificationAsRead(notificationItem.getNotificationId());

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText("Request Accepted");
            alert.setContentText("You have accepted the donation request. Seeker has been notified!");
            alert.showAndWait();

            // Reload feeds
            refreshNotificationFeed();

        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText("Failed to Accept Request");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void handleRejectDonationObject(Donation donation, Notification notificationItem) {
        TextInputDialog reasonDialog = new TextInputDialog();
        reasonDialog.setTitle("Reject Donation Request");
        reasonDialog.setHeaderText("Specify rejection reason details");
        reasonDialog.setContentText("Reason:");

        java.util.Optional<String> reasonResult = reasonDialog.showAndWait();
        if (reasonResult.isPresent()) {
            String reason = reasonResult.get().trim();
            if (reason.isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Warning");
                alert.setContentText("Rejection reason details are required.");
                alert.showAndWait();
                return;
            }

            try {
                BloodRequest request = requestService.getRequestById(donation.getBloodRequestId());
                if (request == null) {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setHeaderText("Reject Request Failed");
                    alert.setContentText("Associated blood request was not found.");
                    alert.showAndWait();
                    return;
                }

                // 1. Reject pending donation
                donationService.rejectPendingDonation(donation.getId());

                // 2. Notify seeker
                Donor donor = donorService.getDonorByUserId(currentUser.getId());
                String donorName = donor != null ? donor.getFullName() : currentUser.getUsername();

                String rejectInfo = String.format(
                    "Donor %s has rejected your blood request for patient %s on %s.\n\n" +
                    "Donor Details:\n" +
                    "- Name: %s\n" +
                    "- Blood Group: %s\n" +
                    "- Phone: %s\n" +
                    "- Location: %s\n\n" +
                    "Rejection Reason:\n%s",
                    donorName, request.getPatientName(), request.getRequiredDate(),
                    donor != null ? donor.getFullName() : "N/A",
                    donor != null ? donor.getBloodGroup() : "N/A",
                    donor != null ? donor.getPhone() : "N/A",
                    donor != null ? donor.getLocation() : "N/A",
                    reason
                );

                notificationService.createNotification(
                    request.getSeekerId(),
                    "Donation Request Rejected",
                    rejectInfo,
                    "SYSTEM"
                );

                // Mark the donor's donation request notification as read
                notificationService.markNotificationAsRead(notificationItem.getNotificationId());

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Success");
                alert.setHeaderText("Request Rejected");
                alert.setContentText("You have rejected the donation request.");
                alert.showAndWait();

                // Reload feeds
                refreshNotificationFeed();

            } catch (Exception e) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText("Failed to Reject Request");
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            }
        }
    }
}
