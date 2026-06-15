package com.bloodlink.controller;

import com.bloodlink.exception.AuthenticationException;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.User;
import com.bloodlink.service.AuthService;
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
 * Controller class for login and registration operations.
 * Binds UI inputs from login.fxml to the AuthService business layer.
 */
public class AuthController {

    private final AuthService authService = new AuthService();
    private boolean isLoginMode = true; // State tracker: true = Login, false = Register

    @FXML
    private Label formTitle;

    @FXML
    private Label statusLabel;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private VBox emailContainer;

    @FXML
    private TextField emailField;

    @FXML
    private VBox roleContainer;

    @FXML
    private ComboBox<User.Role> roleComboBox;

    @FXML
    private Button actionButton;

    @FXML
    private Hyperlink toggleLink;

    /**
     * Called automatically by FXML loader after all elements are bound.
     * Pre-populates the roles drop-down list.
     */
    @FXML
    public void initialize() {
        // Load role choices into the combobox
        roleComboBox.getItems().setAll(User.Role.values());
        clearFields();
    }

    /**
     * Action handler for the primary Sign In / Sign Up button click.
     * 
     * @param event the ActionEvent
     */
    @FXML
    void handleAuthAction(ActionEvent event) {
        statusLabel.setText("");
        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            if (isLoginMode) {
                // 1. Attempt login
                User authenticatedUser = authService.login(username, password);
                
                statusLabel.setStyle("-fx-text-fill: #2a9d8f;"); // Success green
                statusLabel.setText("Login successful! Loading dashboard...");
                System.out.println("[AuthController] Login success for user: " + authenticatedUser.getUsername());

                // 2. Redirect to Dashboard Screen
                navigateToDashboard();

            } else {
                // 1. Attempt registration
                String email = emailField.getText();
                User.Role role = roleComboBox.getValue();

                authService.register(username, password, email, role);

                statusLabel.setStyle("-fx-text-fill: #2a9d8f;");
                statusLabel.setText("Registration successful! Switching to Sign In mode.");
                System.out.println("[AuthController] Registration success for user: " + username);

                // 2. Reset form to Login Mode automatically
                switchToLoginMode();
            }
        } catch (ValidationException | AuthenticationException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;"); // Error red
            statusLabel.setText(e.getMessage());
            System.err.println("[AuthController] Authentication failed: " + e.getMessage());
        } catch (DatabaseException e) {
            statusLabel.setStyle("-fx-text-fill: #e63946;");
            statusLabel.setText("A database error occurred. Please contact system administrator.");
            System.err.println("[AuthController] Database error during authentication: " + e.getMessage());
        }
    }

    /**
     * Action handler for toggling between Sign In and Sign Up modes.
     * 
     * @param event the ActionEvent
     */
    @FXML
    void handleToggleMode(ActionEvent event) {
        if (isLoginMode) {
            switchToRegisterMode();
        } else {
            switchToLoginMode();
        }
    }

    private void switchToRegisterMode() {
        isLoginMode = false;
        formTitle.setText("Create New Account");
        actionButton.setText("Sign Up");
        toggleLink.setText("Already have an account? Sign In");
        
        // Make email and role elements visible and managed in layout calculations
        emailContainer.setManaged(true);
        emailContainer.setVisible(true);
        roleContainer.setManaged(true);
        roleContainer.setVisible(true);
        
        clearFields();
    }

    private void switchToLoginMode() {
        isLoginMode = true;
        formTitle.setText("Welcome Back");
        actionButton.setText("Sign In");
        toggleLink.setText("Don't have an account? Sign Up");
        
        // Hide email and role elements from visual rendering and layout allocation
        emailContainer.setManaged(false);
        emailContainer.setVisible(false);
        roleContainer.setManaged(false);
        roleContainer.setVisible(false);
        
        clearFields();
    }

    private void clearFields() {
        usernameField.clear();
        passwordField.clear();
        emailField.clear();
        roleComboBox.setValue(null);
        statusLabel.setText("");
    }

    /**
     * Loads the dashboard.fxml screen and switches the current stage context.
     */
    private void navigateToDashboard() {
        try {
            // Locate the dashboard.fxml file from views resources
            Parent dashboardRoot = FXMLLoader.load(getClass().getResource("/views/dashboard.fxml"));
            
            // Get active stage window reference
            Stage stage = (Stage) actionButton.getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(dashboardRoot);
            } else {
                stage.setScene(new Scene(dashboardRoot));
            }
            stage.setTitle("BloodLink - Main Dashboard");
            stage.show();
        } catch (IOException e) {
            System.err.println("[AuthController] Failed to load dashboard.fxml screen: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #f4a261;"); // Warning amber
            statusLabel.setText("Login verified. (Dashboard FXML file missing or incomplete)");
        }
    }
}
