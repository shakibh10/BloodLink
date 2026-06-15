package com.bloodlink.controller;

import com.bloodlink.exception.DatabaseException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.model.User;
import com.bloodlink.model.Donor;
import com.bloodlink.service.RequestService;
import com.bloodlink.service.DonorService;
import com.bloodlink.service.MatchingService;
import com.bloodlink.service.NotificationService;
import com.bloodlink.util.SessionManager;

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
import java.util.stream.Collectors;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Controller class managing the Blood Request lifecycle, forms, and filters.
 * Binds request.fxml elements to RequestService operations.
 */
public class RequestController {

    private final RequestService requestService = new RequestService();
    private final DonorService donorService = new DonorService();
    private final MatchingService matchingService = new MatchingService();
    private final NotificationService notificationService = new NotificationService();
    private final ObservableList<BloodRequest> observableRequestList = FXCollections.observableArrayList();
    private BloodRequest selectedRequest = null; // Tracks active row selection

    private User currentUser;
    private boolean isDonorRole = false;
    private boolean isSeekerRole = false;

    @FXML
    private VBox formPanel;

    @FXML
    private Button backButton;

    @FXML
    private Label statusLabel;

    @FXML
    private TextField patientNameField;

    @FXML
    private ComboBox<String> bloodGroupComboBox;

    @FXML
    private TextField locationField;

    @FXML
    private ComboBox<BloodRequest.UrgencyLevel> urgencyComboBox;

    @FXML
    private DatePicker requiredDatePicker;

    @FXML
    private Button submitButton;

    @FXML
    private Button clearButton;

    @FXML
    private ComboBox<String> searchBloodComboBox;

    @FXML
    private TextField searchLocationField;

    @FXML
    private ComboBox<BloodRequest.RequestStatus> searchStatusComboBox;

    @FXML
    private Button searchButton;

    @FXML
    private Button resetButton;

    @FXML
    private TableView<BloodRequest> requestTable;

    @FXML
    private TableColumn<BloodRequest, Integer> idCol;

    @FXML
    private TableColumn<BloodRequest, String> patientCol;

    @FXML
    private TableColumn<BloodRequest, String> acceptedByCol;

    @FXML
    private TableColumn<BloodRequest, String> bloodGroupCol;

    @FXML
    private TableColumn<BloodRequest, String> locationCol;

    @FXML
    private TableColumn<BloodRequest, BloodRequest.UrgencyLevel> urgencyCol;

    @FXML
    private TableColumn<BloodRequest, BloodRequest.RequestStatus> statusCol;

    @FXML
    private TableColumn<BloodRequest, LocalDate> requiredDateCol;

    @FXML
    private Button completeButton;

    @FXML
    private Button cancelButton;

    @FXML
    private Button donateButton;

    /**
     * Initializes cell property factories, combobox selections,
     * cell decorators (for coloring urgency and status), table listeners, and loads records.
     */
    @FXML
    public void initialize() {
        // 0. Fetch current user context
        currentUser = SessionManager.getCurrentUser();
        if (currentUser != null) {
            isDonorRole = currentUser.getRole() == User.Role.DONOR;
            isSeekerRole = currentUser.getRole() == User.Role.SEEKER;
        }

        // 1. Populate Dropdown Options
        String[] bloodGroups = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
        bloodGroupComboBox.getItems().setAll(bloodGroups);
        searchBloodComboBox.getItems().setAll(bloodGroups);

        urgencyComboBox.getItems().setAll(BloodRequest.UrgencyLevel.values());
        searchStatusComboBox.getItems().setAll(BloodRequest.RequestStatus.values());

        // 2. Map Table Columns to Model property getters
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        patientCol.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        acceptedByCol.setCellValueFactory(new PropertyValueFactory<>("acceptedBy"));
        bloodGroupCol.setCellValueFactory(new PropertyValueFactory<>("bloodGroup"));
        locationCol.setCellValueFactory(new PropertyValueFactory<>("location"));
        urgencyCol.setCellValueFactory(new PropertyValueFactory<>("urgencyLevel"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        requiredDateCol.setCellValueFactory(new PropertyValueFactory<>("requiredDate"));

        // Add styling for acceptedByCol
        acceptedByCol.setCellFactory(column -> new TableCell<BloodRequest, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("—".equals(item)) {
                        setStyle("-fx-text-fill: #8d99ae;");
                    } else {
                        setStyle("-fx-text-fill: #2a9d8f; -fx-font-weight: bold;"); // Green highlight for donor
                    }
                }
            }
        });

        // 3. Color-code the Urgency Column cells
        urgencyCol.setCellFactory(column -> new TableCell<BloodRequest, BloodRequest.UrgencyLevel>() {
            @Override
            protected void updateItem(BloodRequest.UrgencyLevel item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.name());
                    if (item == BloodRequest.UrgencyLevel.CRITICAL) {
                        setStyle("-fx-text-fill: #e63946; -fx-font-weight: bold;"); // Crimson
                    } else if (item == BloodRequest.UrgencyLevel.URGENT) {
                        setStyle("-fx-text-fill: #f4a261; -fx-font-weight: bold;"); // Orange
                    } else {
                        setStyle("-fx-text-fill: #f1faee;"); // White
                    }
                }
            }
        });

        // 4. Color-code the Status Column cells
        statusCol.setCellFactory(column -> new TableCell<BloodRequest, BloodRequest.RequestStatus>() {
            @Override
            protected void updateItem(BloodRequest.RequestStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.name());
                    switch (item) {
                        case PENDING -> setStyle("-fx-text-fill: #e9c46a; -fx-font-weight: bold;"); // Yellow
                        case MATCHED -> setStyle("-fx-text-fill: #457b9d; -fx-font-weight: bold;");  // Blue
                        case COMPLETED -> setStyle("-fx-text-fill: #2a9d8f; -fx-font-weight: bold;"); // Green
                        case CANCELLED -> setStyle("-fx-text-fill: #8d99ae; -fx-font-weight: bold;"); // Gray
                    }
                }
            }
        });

        // 5. Attach Row Selection listener to activate controls and bind chosen record
        requestTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                selectedRequest = newSel;
                boolean isOwnRequest = (currentUser != null && newSel.getSeekerId() == currentUser.getId());
                boolean isStatusModifiable = newSel.getStatus() != BloodRequest.RequestStatus.COMPLETED 
                                          && newSel.getStatus() != BloodRequest.RequestStatus.CANCELLED;
                
                boolean canModify = isStatusModifiable && (isOwnRequest || (currentUser != null && currentUser.getRole() == User.Role.ADMIN));
                completeButton.setDisable(!canModify);
                cancelButton.setDisable(!canModify);
                if (isDonorRole && donateButton != null) {
                    donateButton.setDisable(!isStatusModifiable);
                }
            }
        });

        // Disable status action buttons by default
        completeButton.setDisable(true);
        cancelButton.setDisable(true);
        if (donateButton != null) {
            donateButton.setDisable(true);
        }

        // Hide form fields and action buttons for Donors
        if (isDonorRole) {
            if (formPanel != null) { formPanel.setVisible(false); formPanel.setManaged(false); }
            if (completeButton != null) { completeButton.setVisible(false); completeButton.setManaged(false); }
            if (cancelButton != null) { cancelButton.setVisible(false); cancelButton.setManaged(false); }
            if (donateButton != null) { donateButton.setVisible(true); donateButton.setManaged(true); }
        }

        // 6. Load database records into list
        refreshTableData();
    }

    /**
     * Submits the new Blood Request form.
     */
    @FXML
    void handleSubmitRequest(ActionEvent event) {
        if (isDonorRole) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Access Denied: Donors cannot submit requests.");
            return;
        }
        statusLabel.setText("");
        try {
            // Assert active login session exists
            if (!SessionManager.isLoggedIn()) {
                throw new ValidationException("Authentication error: No active user session found. Please log in again.");
            }

            int currentSeekerId = SessionManager.getCurrentUser().getId();
            String patient = patientNameField.getText();
            String bloodGroup = bloodGroupComboBox.getValue();
            String location = locationField.getText();
            BloodRequest.UrgencyLevel urgency = urgencyComboBox.getValue();
            LocalDate requiredDate = requiredDatePicker.getValue();

            BloodRequest newRequest = new BloodRequest(currentSeekerId, patient, bloodGroup, location, 
                                                       urgency, BloodRequest.RequestStatus.PENDING, requiredDate);
            
            requestService.createRequest(newRequest);

            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("Request submitted successfully!");
            
            refreshTableData();
            handleClearForm(null);

        } catch (ValidationException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText(e.getMessage());
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Database write error: Request could not be saved.");
        }
    }

    /**
     * Completes the highlighted request.
     */
    @FXML
    void handleCompleteRequest(ActionEvent event) {
        if (selectedRequest == null) return;
        if (isDonorRole || (isSeekerRole && selectedRequest.getSeekerId() != currentUser.getId())) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Access Denied: You cannot modify this request.");
            return;
        }
        statusLabel.setText("");
        try {
            requestService.completeRequest(selectedRequest.getId());
            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("Request marked as Completed!");
            refreshTableData();
            handleClearForm(null);
        } catch (DatabaseException | ValidationException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText(e.getMessage());
        }
    }

    /**
     * Cancels the highlighted request.
     */
    @FXML
    void handleCancelRequest(ActionEvent event) {
        if (selectedRequest == null) return;
        if (isDonorRole || (isSeekerRole && selectedRequest.getSeekerId() != currentUser.getId())) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Access Denied: You cannot modify this request.");
            return;
        }
        statusLabel.setText("");
        try {
            requestService.cancelRequest(selectedRequest.getId());
            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("Request successfully Cancelled.");
            refreshTableData();
            handleClearForm(null);
        } catch (DatabaseException | ValidationException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText(e.getMessage());
        }
    }

    @FXML
    void handleDonateOffer(ActionEvent event) {
        if (selectedRequest == null) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Please select a blood request from the table first.");
            return;
        }

        try {
            // Load logged-in donor profile
            Donor donor = donorService.getDonorByUserId(currentUser.getId());
            if (donor == null) {
                statusLabel.setStyle("-fx-text-fill: #e63946;");
                statusLabel.setText("You must register your Donor profile first before donating blood.");
                return;
            }

            // Check eligibility (availability) and matching compatibility
            if (!donor.isAvailabilityStatus()) {
                statusLabel.setStyle("-fx-text-fill: #e63946;");
                statusLabel.setText("You are currently ineligible to donate (e.g. within 90 days of last donation).");
                return;
            }

            if (!matchingService.isCompatible(donor.getBloodGroup(), selectedRequest.getBloodGroup())) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Blood Mismatch");
                alert.setHeaderText("Incompatible Blood Group");
                alert.setContentText(String.format("Your blood group (%s) is not compatible with the requested blood group (%s).",
                    donor.getBloodGroup(), selectedRequest.getBloodGroup()));
                alert.showAndWait();
                return;
            }

            // Notify the Seeker
            String msg = String.format("Donor %s (Blood Group: %s) has offered to donate blood for your request (Patient: %s).\n\n" +
                                       "Donor Contact Details:\n" +
                                       "- Phone: %s\n" +
                                       "- Location: %s",
                                       donor.getFullName(), donor.getBloodGroup(), selectedRequest.getPatientName(),
                                       donor.getPhone(), donor.getLocation());

            notificationService.createNotification(
                selectedRequest.getSeekerId(),
                "New Blood Donation Offer",
                msg,
                "SYSTEM"
            );

            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("✔ Donation offer sent successfully! Seeker has been notified with your contact details.");

            Alert success = new Alert(Alert.AlertType.INFORMATION);
            success.setTitle("Donation Offer Sent");
            success.setHeaderText("Offer Sent Successfully");
            success.setContentText("Your offer and contact details have been sent to the Seeker's notifications.");
            success.showAndWait();

        } catch (Exception e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Failed to send donation offer: " + e.getMessage());
        }
    }

    /**
     * Resets input fields and releases selection markers.
     */
    @FXML
    void handleClearForm(ActionEvent event) {
        patientNameField.clear();
        bloodGroupComboBox.setValue(null);
        locationField.clear();
        urgencyComboBox.setValue(null);
        requiredDatePicker.setValue(null);
        
        selectedRequest = null;
        completeButton.setDisable(true);
        cancelButton.setDisable(true);
        requestTable.getSelectionModel().clearSelection();
    }

    /**
     * Filters table rows using search options.
     */
    @FXML
    void handleSearch(ActionEvent event) {
        String filterGroup = searchBloodComboBox.getValue();
        String filterLocation = searchLocationField.getText();
        BloodRequest.RequestStatus filterStatus = searchStatusComboBox.getValue();

        try {
            List<String> validations; // logic placeholder
            List<BloodRequest> results = requestService.searchRequests(filterGroup, filterLocation, filterStatus);
            if (currentUser != null && currentUser.getRole() == User.Role.SEEKER) {
                results = results.stream()
                        .filter(r -> r.getSeekerId() == currentUser.getId())
                        .collect(Collectors.toList());
            }
            observableRequestList.setAll(results);
            requestTable.setItems(observableRequestList);
            statusLabel.setStyle("-fx-text-fill: #f1faee;");
            statusLabel.setText("Filtered records: " + results.size() + " matches found.");
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Error occurred while filtering requests.");
        }
    }

    /**
     * Resets search parameters and loads complete directory.
     */
    @FXML
    void handleResetSearch(ActionEvent event) {
        searchBloodComboBox.setValue(null);
        searchLocationField.clear();
        searchStatusComboBox.setValue(null);
        refreshTableData();
        statusLabel.setText("");
    }

    /**
     * Standard back button routing event.
     */
    @FXML void handleGoToDashboard(ActionEvent event) { navigateToView("/views/dashboard.fxml", "BloodLink - Main Dashboard"); }
    @FXML void handleGoToDonors(ActionEvent event) { navigateToView("/views/donor.fxml", "BloodLink - Donors Directory"); }
    @FXML void handleGoToRequests(ActionEvent event) { navigateToView("/views/request.fxml", "BloodLink - Emergency Requests"); }
    @FXML void handleGoToDonations(ActionEvent event) { navigateToView("/views/donation.fxml", "BloodLink - Donation Tracker"); }
    @FXML void handleGoToNotifications(ActionEvent event) { navigateToView("/views/notification.fxml", "BloodLink - Notification Center"); }
    @FXML void handleGoToAnalytics(ActionEvent event) { navigateToView("/views/analytics.fxml", "BloodLink - Analytics Dashboard"); }
    @FXML void handleGoToSettings(ActionEvent event) { navigateToView("/views/settings.fxml", "BloodLink - System Settings"); }
    @FXML void handleLogout(ActionEvent event) { 
        SessionManager.clearSession(); 
        navigateToView("/views/login.fxml", "BloodLink - System Authentication"); 
    }
    private void navigateToView(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) requestTable.getScene().getWindow();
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

    /**
     * Loads the complete list of requests from the database.
     */
    private void refreshTableData() {
        try {
            List<BloodRequest> list;
            if (currentUser != null && currentUser.getRole() == User.Role.SEEKER) {
                list = requestService.getRequestsBySeeker(currentUser.getId());
            } else {
                list = requestService.getAllRequests();
            }
            observableRequestList.setAll(list);
            requestTable.setItems(observableRequestList);
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Error loading database request registries.");
        }
    }
}
