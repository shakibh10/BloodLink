package com.bloodlink.controller;

import com.bloodlink.exception.AuthenticationException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.User;
import com.bloodlink.service.AuthService;
import com.bloodlink.util.SessionManager;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller managing user login. Admin login is auto-detected by username.
 * When "bloodlink_admin" is typed, the role dropdown and register link are hidden.
 */
public class LoginController {

    private static final String ADMIN_USERNAME = "bloodlink_admin";

    private final AuthService authService = new AuthService();

    @FXML private Label      statusLabel;
    @FXML private TextField  usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<User.Role> roleComboBox;
    @FXML private Button     loginButton;
    @FXML private Hyperlink  registerLink;

    // Wraps the role label + combo so both can be hidden together
    @FXML private VBox       roleSection;
    @FXML private Label      adminHintLabel;

    @FXML
    public void initialize() {
        // Only public roles in the dropdown
        roleComboBox.setItems(FXCollections.observableArrayList(
                User.Role.DONOR,
                User.Role.SEEKER
        ));
        roleComboBox.setPromptText("Select your role");

        // Listen to username field — switch UI mode dynamically
        usernameField.textProperty().addListener((obs, oldVal, newVal) -> {
            boolean isAdmin = ADMIN_USERNAME.equals(newVal.trim());
            roleSection.setVisible(!isAdmin);
            roleSection.setManaged(!isAdmin);
            registerLink.setVisible(!isAdmin);
            registerLink.setManaged(!isAdmin);
            adminHintLabel.setVisible(isAdmin);
            adminHintLabel.setManaged(isAdmin);
        });
    }

    @FXML
    void handleLogin(ActionEvent event) {
        statusLabel.setText("");

        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            if (username == null || username.trim().isEmpty()) {
                throw new ValidationException("Username field cannot be empty.");
            }
            if (password == null || password.trim().isEmpty()) {
                throw new ValidationException("Password field cannot be empty.");
            }

            boolean isAdminAttempt = ADMIN_USERNAME.equals(username.trim());

            if (!isAdminAttempt) {
                User.Role role = roleComboBox.getValue();
                if (role == null) {
                    throw new ValidationException("Please select your account type.");
                }
            }

            User authenticatedUser = authService.login(username.trim(), password);

            // For regular users, verify the selected role matches their account
            if (authenticatedUser.getRole() != User.Role.ADMIN) {
                User.Role selectedRole = roleComboBox.getValue();
                if (selectedRole != null && authenticatedUser.getRole() != selectedRole) {
                    throw new AuthenticationException("The selected role does not match this account.");
                }
            }

            SessionManager.setCurrentUser(authenticatedUser);
            navigateToView("/views/dashboard.fxml", "BloodLink - Main Dashboard");

        } catch (ValidationException | AuthenticationException e) {
            statusLabel.setStyle("-fx-text-fill: #ff4d5a;");
            statusLabel.setText(e.getMessage());
        } catch (Exception e) {
            statusLabel.setStyle("-fx-text-fill: #ff4d5a;");
            statusLabel.setText("Database connectivity error occurred.");
        }
    }

    @FXML
    void handleGoToRegister(ActionEvent event) {
        navigateToView("/views/register.fxml", "BloodLink - Create Account");
    }

    private void navigateToView(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) loginButton.getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(root);
            } else {
                stage.setScene(new Scene(root));
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException e) {
            statusLabel.setStyle("-fx-text-fill: #e9c46a;");
            statusLabel.setText("View routing failed: Layout file is missing.");
        }
    }
}
