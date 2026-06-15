package com.bloodlink.controller;

import com.bloodlink.exception.DatabaseException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.Donation;
import com.bloodlink.model.Donor;
import com.bloodlink.model.User;
import com.bloodlink.service.DonationService;
import com.bloodlink.service.DonorService;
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
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller class managing the Donation Tracking module.
 * Handles donor dropdown loading, donation logging with eligibility checks,
 * table display, and row-based actions.
 */
public class DonationController {

    private final DonationService donationService = new DonationService();
    private final DonorService donorService = new DonorService();
    private final ObservableList<Donation> observableDonationList = FXCollections.observableArrayList();
    private Donation selectedDonation = null;

    @FXML private Button backButton;
    @FXML private Label statusLabel;
    @FXML private ComboBox<Donor> donorComboBox;
    @FXML private TextField bloodRequestField;
    @FXML private DatePicker donationDatePicker;
    @FXML private TextField volumeField;
    @FXML private ComboBox<Donation.DonationStatus> statusComboBox;
    @FXML private Button saveButton;
    @FXML private Button clearButton;
    @FXML private Button deleteButton;

    @FXML private TableView<Donation> donationTable;
    @FXML private TableColumn<Donation, Integer> idCol;
    @FXML private TableColumn<Donation, Integer> donorIdCol;
    @FXML private TableColumn<Donation, Integer> requestIdCol;
    @FXML private TableColumn<Donation, LocalDate> dateCol;
    @FXML private TableColumn<Donation, Integer> volumeCol;
    @FXML private TableColumn<Donation, Donation.DonationStatus> statusCol;

    /**
     * Initializes cell property factories, populates donor dropdown,
     * configures cell decorators, table listeners, and loads records.
     */
    @FXML
    public void initialize() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            javafx.application.Platform.runLater(() -> {
                try {
                    Parent root = FXMLLoader.load(getClass().getResource("/views/dashboard.fxml"));
                    Stage stage = (Stage) statusLabel.getScene().getWindow();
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

        // 1. Populate Donor Dropdown (ComboBox with display formatting)
        loadDonorDropdown();

        // 2. Populate Status Dropdown
        statusComboBox.getItems().setAll(Donation.DonationStatus.values());
        statusComboBox.setValue(Donation.DonationStatus.APPROVED); // Default selection

        // 3. Map Table Columns to Donation Model properties
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        donorIdCol.setCellValueFactory(new PropertyValueFactory<>("donorId"));
        requestIdCol.setCellValueFactory(new PropertyValueFactory<>("bloodRequestId"));
        dateCol.setCellValueFactory(new PropertyValueFactory<>("donationDate"));
        volumeCol.setCellValueFactory(new PropertyValueFactory<>("volumeMl"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));

        // 4. Color-code the Status Column cells
        statusCol.setCellFactory(column -> new TableCell<Donation, Donation.DonationStatus>() {
            @Override
            protected void updateItem(Donation.DonationStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.name());
                    switch (item) {
                        case APPROVED -> setStyle("-fx-text-fill: #2a9d8f; -fx-font-weight: bold;");  // Green
                        case PENDING  -> setStyle("-fx-text-fill: #e9c46a; -fx-font-weight: bold;");  // Yellow
                        case REJECTED -> setStyle("-fx-text-fill: #e63946; -fx-font-weight: bold;");  // Red
                    }
                }
            }
        });

        // 5. Attach Row Selection listener
        donationTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                selectedDonation = newSel;
                deleteButton.setDisable(false);
            }
        });

        // Disable delete by default until selection
        deleteButton.setDisable(true);

        // Set default volume placeholder
        volumeField.setText("450");

        // 6. Load existing data
        refreshTableData();
    }

    /**
     * Loads registered donor profiles into the ComboBox.
     */
    private void loadDonorDropdown() {
        try {
            List<Donor> donors = donorService.getAllDonors();
            donorComboBox.getItems().setAll(donors);

            // Custom display: Show "Name (Blood Group) - ID: X" in dropdown
            donorComboBox.setConverter(new StringConverter<Donor>() {
                @Override
                public String toString(Donor donor) {
                    if (donor == null) return "";
                    return donor.getFullName() + " (" + donor.getBloodGroup() + ") - ID: " + donor.getId();
                }

                @Override
                public Donor fromString(String string) {
                    return null; // Not used for non-editable ComboBox
                }
            });
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Error loading donor profiles.");
        }
    }

    /**
     * Handles Save button click to log a donation.
     */
    @FXML
    void handleSaveDonation(ActionEvent event) {
        statusLabel.setText("");
        try {
            // 1. Validate Donor selection
            Donor selectedDonor = donorComboBox.getValue();
            if (selectedDonor == null) {
                throw new ValidationException("Please select a donor from the dropdown.");
            }

            // 2. Parse optional Request ID (may be empty or null)
            Integer bloodRequestId = null;
            String reqIdText = bloodRequestField.getText();
            if (reqIdText != null && !reqIdText.trim().isEmpty()) {
                try {
                    bloodRequestId = Integer.parseInt(reqIdText.trim());
                } catch (NumberFormatException e) {
                    throw new ValidationException("Request ID must be a valid number.");
                }
            }

            // 3. Get Date
            LocalDate donationDate = donationDatePicker.getValue();

            // 4. Parse volume
            int volume;
            try {
                volume = Integer.parseInt(volumeField.getText().trim());
            } catch (NumberFormatException e) {
                throw new ValidationException("Volume must be a valid number (e.g. 450).");
            }

            // 5. Get Status
            Donation.DonationStatus donationStatus = statusComboBox.getValue();
            if (donationStatus == null) {
                throw new ValidationException("Please select a verification status.");
            }

            // 6. Create and record
            Donation newDonation = new Donation(selectedDonor.getId(), bloodRequestId, donationDate, volume, donationStatus);
            donationService.recordDonation(newDonation);

            statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
            statusLabel.setText("Donation logged successfully! Donor availability updated.");

            refreshTableData();
            loadDonorDropdown(); // Refresh donor list (availability may have changed)
            handleClearForm(null);

        } catch (ValidationException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText(e.getMessage());
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Database error: Could not log donation event.");
        }
    }

    /**
     * Handles Delete button click for selected donation.
     */
    @FXML
    void handleDeleteDonation(ActionEvent event) {
        if (selectedDonation == null) return;
        statusLabel.setText("");

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
            "Are you sure you want to delete donation log ID: " + selectedDonation.getId() + "?",
            ButtonType.YES, ButtonType.NO);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText(null);

        confirmation.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    donationService.deleteDonation(selectedDonation.getId());
                    statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
                    statusLabel.setText("Donation log deleted successfully.");
                    refreshTableData();
                    handleClearForm(null);
                } catch (DatabaseException e) {
                    statusLabel.setStyle("-fx-text-fill: #e63946;");
                    statusLabel.setText("Database error: Could not delete donation.");
                }
            }
        });
    }

    /**
     * Resets form inputs and clears selections.
     */
    @FXML
    void handleClearForm(ActionEvent event) {
        donorComboBox.setValue(null);
        bloodRequestField.clear();
        donationDatePicker.setValue(null);
        volumeField.setText("450");
        statusComboBox.setValue(Donation.DonationStatus.APPROVED);

        selectedDonation = null;
        deleteButton.setDisable(true);
        donationTable.getSelectionModel().clearSelection();
    }

    /**
     * Back navigation to dashboard.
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

    /**
     * Fetches complete donation history and updates table.
     */
    private void refreshTableData() {
        try {
            List<Donation> list = donationService.getAllDonations();
            observableDonationList.setAll(list);
            donationTable.setItems(observableDonationList);
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Error loading donation records.");
        }
    }
}
