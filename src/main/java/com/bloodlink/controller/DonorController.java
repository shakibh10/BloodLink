package com.bloodlink.controller;

import com.bloodlink.exception.DatabaseException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.Donor;
import com.bloodlink.model.User;
import com.bloodlink.model.Donation;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.service.DonorService;
import com.bloodlink.service.DonationService;
import com.bloodlink.service.RequestService;
import com.bloodlink.service.NotificationService;
import com.bloodlink.util.SessionManager;
import com.bloodlink.util.ConfigManager;
import java.time.temporal.ChronoUnit;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/**
 * Role-aware Donor page controller.
 *
 * ADMIN  → Full CRUD, sees all donors, filter bar + table.
 * DONOR  → Can only view/edit their own profile + upload profile picture.
 */
public class DonorController {

    // Folder where profile pictures are stored (created automatically)
    private static final String PROFILE_PICS_DIR =
            System.getProperty("user.home") + File.separator + ".bloodlink" + File.separator + "profiles";

    private final DonorService        donorService        = new DonorService();
    private final DonationService     donationService     = new DonationService();
    private final RequestService      requestService      = new RequestService();
    private final NotificationService notificationService = new NotificationService();
    private final ObservableList<Donor> observableDonorList = FXCollections.observableArrayList();

    private Donor selectedDonor = null;
    private User  currentUser;
    private boolean isDonorRole  = false;
    private boolean isSeekerRole = false;

    // ── Header ────────────────────────────────────────────────────────────────
    @FXML private Label  welcomeUserLabel;
    @FXML private Button logoutButton;
    @FXML private Button notificationsButton;

    // ── Sidebar Buttons ──
    @FXML private Button donationSidebarButton;
    @FXML private Button analyticsSidebarButton;
    @FXML private Button settingsSidebarButton;

    // ── Edit Form ─────────────────────────────────────────────────────────────
    @FXML private VBox       formPanel;
    @FXML private Label      formTitleLabel;
    @FXML private Label      statusLabel;
    @FXML private TextField  nameField;
    @FXML private ComboBox<String> bloodGroupComboBox;
    @FXML private TextField  locationField;
    @FXML private TextField  phoneField;
    @FXML private DatePicker lastDonationDatePicker;
    @FXML private CheckBox   availabilityCheckBox;
    @FXML private Button     saveButton;
    @FXML private Button     clearButton;
    @FXML private Button     deleteButton;

    // ── Admin filter / table ──────────────────────────────────────────────────
    @FXML private HBox                 filterBar;
    @FXML private ComboBox<String>     searchBloodComboBox;
    @FXML private TextField            searchLocationField;
    @FXML private TableView<Donor>     donorTable;
    @FXML private TableColumn<Donor, Integer>   idCol;
    @FXML private TableColumn<Donor, String>    nameCol;
    @FXML private TableColumn<Donor, String>    bloodGroupCol;
    @FXML private TableColumn<Donor, String>    locationCol;
    @FXML private TableColumn<Donor, String>    phoneCol;
    @FXML private TableColumn<Donor, Boolean>   availabilityCol;
    @FXML private TableColumn<Donor, LocalDate> lastDonationCol;

    // ── Donor self-profile card ────────────────────────────────────────────────
    @FXML private VBox      donorInfoCard;
    @FXML private VBox      avatarContainer;
    @FXML private ImageView profileImageView;
    @FXML private Label     avatarInitialsLabel;
    @FXML private Label     profileNameLabel;
    @FXML private Label     profileBloodGroupLabel;
    @FXML private Label     profileLocationLabel;
    @FXML private Label     profilePhoneLabel;
    @FXML private Label     profileLastDonationLabel;
    @FXML private Label     profileAvailabilityLabel;
    @FXML private Label     infoStatusLabel;
    @FXML private Button    changePhotoButton;

    // ── Seeker Actions ──
    @FXML private HBox      seekerActionsRow;

    // ─────────────────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        currentUser = SessionManager.getCurrentUser();
        isDonorRole = (currentUser != null && currentUser.getRole() == User.Role.DONOR);
        isSeekerRole = (currentUser != null && currentUser.getRole() == User.Role.SEEKER);

        if (currentUser != null) {
            welcomeUserLabel.setText("Welcome, " + currentUser.getUsername()
                    + " (" + currentUser.getRole().name() + ")");
            try {
                int unread = notificationService.getUnreadCount(currentUser.getId());
                notificationsButton.setText("Notifications (" + unread + ")");
            } catch (Exception ignore) {
                notificationsButton.setText("Notifications (0)");
            }
        }

        // Hide admin components from non-admins
        boolean isAdmin = (currentUser != null && currentUser.getRole() == User.Role.ADMIN);
        if (!isAdmin) {
            if (donationSidebarButton != null) { donationSidebarButton.setVisible(false); donationSidebarButton.setManaged(false); }
            if (analyticsSidebarButton != null) { analyticsSidebarButton.setVisible(false); analyticsSidebarButton.setManaged(false); }
            if (settingsSidebarButton != null) { settingsSidebarButton.setVisible(false); settingsSidebarButton.setManaged(false); }
        }

        // Blood group options
        String[] bloodGroups = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
        bloodGroupComboBox.getItems().setAll(bloodGroups);
        searchBloodComboBox.getItems().setAll(bloodGroups);

        // Table bindings
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        bloodGroupCol.setCellValueFactory(new PropertyValueFactory<>("bloodGroup"));
        locationCol.setCellValueFactory(new PropertyValueFactory<>("location"));
        phoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        availabilityCol.setCellValueFactory(new PropertyValueFactory<>("availabilityStatus"));
        lastDonationCol.setCellValueFactory(new PropertyValueFactory<>("lastDonationDate"));

        availabilityCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Boolean v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); }
                else if (v) { setText("Eligible");   setStyle("-fx-text-fill: #2a9d8f; -fx-font-weight: bold;"); }
                else        { setText("Ineligible"); setStyle("-fx-text-fill: #e63946; -fx-font-weight: bold;"); }
            }
        });

        donorTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> { if (sel != null && !isSeekerRole) bindDonorToForm(sel); });
        if (isSeekerRole) {
            donorTable.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) -> {
                boolean hasSelection = (sel != null);
                seekerActionsRow.setVisible(hasSelection);
                seekerActionsRow.setManaged(hasSelection);
            });
        }

        deleteButton.setDisable(true);

        if (isDonorRole) {
            applyDonorMode();
        } else if (isSeekerRole) {
            applySeekerMode();
        } else {
            refreshTableData();
        }
    }

    private void applySeekerMode() {
        if (formPanel != null) {
            formPanel.setVisible(false);
            formPanel.setManaged(false);
        }
        if (donorInfoCard != null) {
            donorInfoCard.setVisible(false);
            donorInfoCard.setManaged(false);
        }
        if (filterBar != null) {
            filterBar.setVisible(true);
            filterBar.setManaged(true);
        }
        if (donorTable != null) {
            donorTable.setVisible(true);
            donorTable.setManaged(true);
        }
        refreshTableData();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DONOR mode — personal profile only
    // ─────────────────────────────────────────────────────────────────────────

    private void applyDonorMode() {
        // Hide admin-only elements
        filterBar.setVisible(false);   filterBar.setManaged(false);
        donorTable.setVisible(false);  donorTable.setManaged(false);
        deleteButton.setVisible(false); deleteButton.setManaged(false);
        clearButton.setVisible(false);  clearButton.setManaged(false);

        // Show profile card
        donorInfoCard.setVisible(true); donorInfoCard.setManaged(true);

        Donor existing = donorService.getDonorByUserId(currentUser.getId());

        if (existing != null) {
            bindDonorToForm(existing);
            formTitleLabel.setText("Edit My Profile");
            saveButton.setText("Update My Profile");
            refreshProfileCard(existing);
            infoStatusLabel.setText("✔  Your donor profile is active. Keep your details up to date.");
            infoStatusLabel.setStyle("-fx-text-fill: #2a9d8f; -fx-font-size: 12px; -fx-font-style: italic;");
        } else {
            formTitleLabel.setText("Register as Donor");
            saveButton.setText("Save My Profile");
            showEmptyProfileCard();
            infoStatusLabel.setText("⚠  You haven't registered your donor profile yet. Fill in the form and save.");
            infoStatusLabel.setStyle("-fx-text-fill: #f4a261; -fx-font-size: 12px; -fx-font-style: italic;");
        }
    }

    /** Populates the beautiful profile card with real donor data. */
    private void refreshProfileCard(Donor donor) {
        profileNameLabel.setText(donor.getFullName() != null ? donor.getFullName() : "—");
        profileBloodGroupLabel.setText(donor.getBloodGroup() != null ? "🩸 " + donor.getBloodGroup() : "—");
        profileLocationLabel.setText(donor.getLocation() != null && !donor.getLocation().isEmpty()
                ? donor.getLocation() : "Not specified");
        profilePhoneLabel.setText(donor.getPhone() != null && !donor.getPhone().isEmpty()
                ? donor.getPhone() : "Not specified");
        profileLastDonationLabel.setText(donor.getLastDonationDate() != null
                ? donor.getLastDonationDate().toString() : "Never donated");

        if (donor.isAvailabilityStatus()) {
            profileAvailabilityLabel.setText("✅  Eligible to Donate");
            profileAvailabilityLabel.setStyle("-fx-text-fill: #2a9d8f; -fx-font-size: 15px; -fx-font-weight: bold;");
        } else {
            profileAvailabilityLabel.setText("🔴  Currently Ineligible");
            profileAvailabilityLabel.setStyle("-fx-text-fill: #e63946; -fx-font-size: 15px; -fx-font-weight: bold;");
        }

        // Initials avatar
        String initials = buildInitials(donor.getFullName());
        avatarInitialsLabel.setText(initials);

        // Profile picture (if saved)
        loadProfileImage(donor.getProfilePicturePath());
    }

    private void showEmptyProfileCard() {
        profileNameLabel.setText("Not Registered");
        profileBloodGroupLabel.setText("—");
        profileLocationLabel.setText("—");
        profilePhoneLabel.setText("—");
        profileLastDonationLabel.setText("—");
        profileAvailabilityLabel.setText("—");
        profileAvailabilityLabel.setStyle("-fx-text-fill: #8d99ae; -fx-font-size: 15px;");
        avatarInitialsLabel.setText("?");
    }

    /** Loads a profile image from disk into the ImageView with circular clip. */
    private void loadProfileImage(String path) {
        if (path == null || path.isBlank()) {
            profileImageView.setVisible(false);
            profileImageView.setManaged(false);
            avatarInitialsLabel.setVisible(true);
            avatarInitialsLabel.setManaged(true);
            return;
        }
        File imgFile = new File(path);
        if (!imgFile.exists()) {
            profileImageView.setVisible(false);
            profileImageView.setManaged(false);
            avatarInitialsLabel.setVisible(true);
            avatarInitialsLabel.setManaged(true);
            return;
        }
        try {
            Image img = new Image(imgFile.toURI().toString(), 104, 104, false, true);
            profileImageView.setImage(img);

            // Apply circular clip
            Circle clip = new Circle(52, 52, 52);
            profileImageView.setClip(clip);

            profileImageView.setVisible(true);
            profileImageView.setManaged(true);
            avatarInitialsLabel.setVisible(false);
            avatarInitialsLabel.setManaged(false);
        } catch (Exception e) {
            profileImageView.setVisible(false);
            profileImageView.setManaged(false);
            avatarInitialsLabel.setVisible(true);
            avatarInitialsLabel.setManaged(true);
        }
    }

    /** Handles profile picture upload via FileChooser. */
    @FXML
    void handleChangePhoto(ActionEvent event) {
        if (!isDonorRole) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Picture");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        File selected = chooser.showOpenDialog(changePhotoButton.getScene().getWindow());
        if (selected == null) return;

        try {
            // Copy to local profiles directory
            Path profilesDir = Paths.get(PROFILE_PICS_DIR);
            Files.createDirectories(profilesDir);

            String ext = selected.getName().substring(selected.getName().lastIndexOf('.'));
            String fileName = "donor_" + currentUser.getId() + ext;
            Path destination = profilesDir.resolve(fileName);

            try (InputStream in  = Files.newInputStream(selected.toPath());
                 OutputStream out = Files.newOutputStream(destination)) {
                in.transferTo(out);
            }

            // Update DB
            Donor existing = donorService.getDonorByUserId(currentUser.getId());
            if (existing != null) {
                existing.setProfilePicturePath(destination.toString());
                donorService.updateDonor(existing);
                loadProfileImage(destination.toString());
                statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
                statusLabel.setText("✔ Profile picture updated!");
            } else {
                statusLabel.setStyle("-fx-text-fill: #f4a261;");
                statusLabel.setText("Save your profile first before uploading a picture.");
            }

        } catch (IOException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Failed to upload photo: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Save / Update
    // ─────────────────────────────────────────────────────────────────────────

    @FXML
    void handleSaveDonor(ActionEvent event) {
        if (isSeekerRole) return;
        statusLabel.setText("");
        try {
            String    name         = nameField.getText();
            String    bloodGroup   = bloodGroupComboBox.getValue();
            String    location     = locationField.getText();
            String    phone        = phoneField.getText();
            LocalDate lastDonation = lastDonationDatePicker.getValue();
            boolean   isAvailable  = availabilityCheckBox.isSelected();

            if (selectedDonor == null) {
                Integer userId = isDonorRole ? currentUser.getId() : null;

                if (isDonorRole) {
                    Donor check = donorService.getDonorByUserId(currentUser.getId());
                    if (check != null) {
                        statusLabel.setStyle("-fx-text-fill: #e63946;");
                        statusLabel.setText("You already have a profile. Update it instead.");
                        bindDonorToForm(check);
                        return;
                    }
                }

                Donor newDonor = new Donor(userId, name, bloodGroup, location, phone, isAvailable);
                newDonor.setLastDonationDate(lastDonation);
                donorService.createDonor(newDonor);

                statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
                statusLabel.setText(isDonorRole ? "✔ Your donor profile was created!" : "Donor record created successfully!");

                if (isDonorRole) {
                    Donor saved = donorService.getDonorByUserId(currentUser.getId());
                    if (saved != null) {
                        bindDonorToForm(saved);
                        saveButton.setText("Update My Profile");
                        refreshProfileCard(saved);
                        infoStatusLabel.setText("✔  Profile registered successfully!");
                        infoStatusLabel.setStyle("-fx-text-fill: #2a9d8f; -fx-font-size: 12px; -fx-font-style: italic;");
                    }
                }
            } else {
                selectedDonor.setFullName(name);
                selectedDonor.setBloodGroup(bloodGroup);
                selectedDonor.setLocation(location);
                selectedDonor.setPhone(phone);
                selectedDonor.setLastDonationDate(lastDonation);
                selectedDonor.setAvailabilityStatus(isAvailable);
                donorService.updateDonor(selectedDonor);

                statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
                statusLabel.setText(isDonorRole ? "✔ Profile updated!" : "Donor record updated.");

                if (isDonorRole) refreshProfileCard(selectedDonor);
            }

            if (!isDonorRole) {
                refreshTableData();
                handleClearForm(null);
            }

        } catch (ValidationException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText(e.getMessage());
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Database error. Operation aborted.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Admin-only actions
    // ─────────────────────────────────────────────────────────────────────────

    @FXML
    void handleDeleteDonor(ActionEvent event) {
        if (selectedDonor == null || isDonorRole || isSeekerRole) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete donor: " + selectedDonor.getFullName() + "?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Deletion"); confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(r -> {
            if (r == ButtonType.YES) {
                try {
                    donorService.deleteDonor(selectedDonor.getId());
                    statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
                    statusLabel.setText("Donor profile deleted.");
                    refreshTableData(); handleClearForm(null);
                } catch (DatabaseException e) {
                    statusLabel.setStyle("-fx-text-fill: #e63946;");
                    statusLabel.setText("Could not delete donor.");
                }
            }
        });
    }

    @FXML void handleClearForm(ActionEvent event) {
        nameField.clear(); bloodGroupComboBox.setValue(null);
        locationField.clear(); phoneField.clear();
        lastDonationDatePicker.setValue(null);
        availabilityCheckBox.setSelected(true);
        selectedDonor = null;
        saveButton.setText(isDonorRole ? "Save My Profile" : "Save Donor");
        deleteButton.setDisable(true);
        donorTable.getSelectionModel().clearSelection();
    }

    @FXML void handleSearch(ActionEvent event) {
        if (isDonorRole) return;
        try {
            List<Donor> results = donorService.searchDonors(
                    searchBloodComboBox.getValue(), searchLocationField.getText(), null);
            observableDonorList.setAll(results);
            donorTable.setItems(observableDonorList);
            statusLabel.setStyle("-fx-text-fill: #f1faee;");
            statusLabel.setText("Filtered: " + results.size() + " matches.");
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Search error.");
        }
    }

    @FXML void handleResetSearch(ActionEvent event) {
        if (isDonorRole) return;
        searchBloodComboBox.setValue(null); searchLocationField.clear();
        refreshTableData(); statusLabel.setText("");
    }

    @FXML
    void handleRequestDonation(ActionEvent event) {
        Donor donor = donorTable.getSelectionModel().getSelectedItem();
        if (donor == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("No Donor Selected");
            alert.setHeaderText("Please select a donor");
            alert.setContentText("Please select a donor from the table first.");
            alert.showAndWait();
            return;
        }

        try {
            List<BloodRequest> seekerRequests = requestService.getRequestsBySeeker(currentUser.getId());
            List<BloodRequest> matchingRequests = seekerRequests.stream()
                .filter(r -> r.getStatus() == BloodRequest.RequestStatus.PENDING)
                .filter(r -> r.getBloodGroup().equalsIgnoreCase(donor.getBloodGroup()))
                .toList();

            if (matchingRequests.isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Matching Requests");
                alert.setHeaderText("No Compatible Pending Requests");
                alert.setContentText("You don't have any pending blood requests for group " + donor.getBloodGroup() + ".\n\nPlease go to Blood Requests to create a pending request for group " + donor.getBloodGroup() + " first.");
                alert.showAndWait();
                return;
            }

            List<String> requestChoices = new java.util.ArrayList<>();
            for (BloodRequest r : matchingRequests) {
                requestChoices.add("ID " + r.getId() + " - " + r.getPatientName() + " (Date: " + r.getRequiredDate() + ")");
            }

            ChoiceDialog<String> choiceDialog = new ChoiceDialog<>(requestChoices.get(0), requestChoices);
            choiceDialog.setTitle("Request Blood Donation");
            choiceDialog.setHeaderText("Select a blood request to send to " + donor.getFullName());
            choiceDialog.setContentText("Your requests:");

            java.util.Optional<String> result = choiceDialog.showAndWait();
            if (result.isPresent()) {
                int selectedIdx = requestChoices.indexOf(result.get());
                BloodRequest selectedReq = matchingRequests.get(selectedIdx);

                // Check eligibility match
                boolean dateMatches = false;
                if (donor.getLastDonationDate() == null) {
                    dateMatches = true;
                } else {
                    long gap = ChronoUnit.DAYS.between(donor.getLastDonationDate(), selectedReq.getRequiredDate());
                    dateMatches = (gap >= ConfigManager.getDonationIntervalDays());
                }

                if (!dateMatches) {
                    long gap = ChronoUnit.DAYS.between(donor.getLastDonationDate(), selectedReq.getRequiredDate());
                    long remaining = ConfigManager.getDonationIntervalDays() - gap;
                    LocalDate nextEligible = donor.getLastDonationDate().plusDays(ConfigManager.getDonationIntervalDays());

                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Date Mismatch");
                    alert.setHeaderText("Donor is not eligible on requested date.");
                    alert.setContentText(String.format("Donor's last donation date is %s.\nThey will become eligible on %s (%d days after requested date).", 
                        donor.getLastDonationDate(), nextEligible, remaining));
                    alert.showAndWait();
                    return;
                }

                // Create pending donation request
                Donation pendingDonation = new Donation(donor.getId(), selectedReq.getId(), selectedReq.getRequiredDate(), 450, Donation.DonationStatus.PENDING);
                donationService.createPendingDonation(pendingDonation);

                // Notify donor
                if (donor.getUserId() != null) {
                    notificationService.createNotification(
                        donor.getUserId(),
                        "New Donation Request",
                        String.format("You have received a new blood donation request.\n\n" +
                                      "Seeker Details:\n" +
                                      "- Username: %s\n" +
                                      "- Email: %s\n\n" +
                                      "Request Details:\n" +
                                      "- Patient Name: %s\n" +
                                      "- Required Date: %s\n" +
                                      "- Place: %s", 
                            currentUser.getUsername(), currentUser.getEmail(), selectedReq.getPatientName(), selectedReq.getRequiredDate(), selectedReq.getLocation()),
                        "EMERGENCY"
                    );
                }

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Request Sent");
                alert.setHeaderText("Donation Request Transmitted");
                alert.setContentText("Donation request successfully sent to " + donor.getFullName() + "!");
                alert.showAndWait();
            }
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Request Failed");
            alert.setHeaderText("Error Sending Request");
            alert.setContentText("Failed to request donation: " + e.getMessage());
        }
    }


    // ─────────────────────────────────────────────────────────────────────────
    // Navigation
    // ─────────────────────────────────────────────────────────────────────────

    @FXML void handleGoToDashboard(ActionEvent e)    { nav("/views/dashboard.fxml",   "BloodLink - Dashboard"); }
    @FXML void handleGoToDonors(ActionEvent e)       { nav("/views/donor.fxml",        "BloodLink - Donors"); }
    @FXML void handleGoToRequests(ActionEvent e)     { nav("/views/request.fxml",      "BloodLink - Requests"); }
    @FXML void handleGoToDonations(ActionEvent e)    { nav("/views/donation.fxml",     "BloodLink - Donations"); }
    @FXML void handleGoToNotifications(ActionEvent e){ nav("/views/notification.fxml", "BloodLink - Notifications"); }
    @FXML void handleGoToAnalytics(ActionEvent e)    { nav("/views/analytics.fxml",    "BloodLink - Analytics"); }
    @FXML void handleGoToSettings(ActionEvent e)     { nav("/views/settings.fxml",     "BloodLink - Settings"); }
    @FXML void handleLogout(ActionEvent e) {
        SessionManager.clearSession(); nav("/views/login.fxml", "BloodLink - Login");
    }

    private void nav(String path, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(path));
            Stage stage = (Stage) welcomeUserLabel.getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(root);
            } else {
                stage.setScene(new Scene(root));
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException e) {
            statusLabel.setText("Navigation error: " + path);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void refreshTableData() {
        try {
            observableDonorList.setAll(donorService.getAllDonors());
            donorTable.setItems(observableDonorList);
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("Error loading donor list.");
        }
    }


    private void bindDonorToForm(Donor donor) {
        selectedDonor = donor;
        nameField.setText(donor.getFullName());
        bloodGroupComboBox.setValue(donor.getBloodGroup());
        locationField.setText(donor.getLocation());
        phoneField.setText(donor.getPhone());
        lastDonationDatePicker.setValue(donor.getLastDonationDate());
        availabilityCheckBox.setSelected(donor.isAvailabilityStatus());
        saveButton.setText(isDonorRole ? "Update My Profile" : "Update Donor");
        if (!isDonorRole) deleteButton.setDisable(false);
    }

    private String buildInitials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return (parts[0].charAt(0) + "" + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

}
