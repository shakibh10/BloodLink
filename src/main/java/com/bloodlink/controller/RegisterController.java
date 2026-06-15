package com.bloodlink.controller;

import com.bloodlink.exception.AuthenticationException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.User;
import com.bloodlink.service.AuthService;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller class managing user registration operations.
 * Binds UI inputs, calls register business logic, and routes back to login.
 */
public class RegisterController {

    private final AuthService authService = new AuthService();

    @FXML private Label statusLabel;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<User.Role> roleComboBox;
    @FXML private Button registerButton;
    @FXML private Hyperlink loginLink;

    /**
     * Initializes ComboBox with account role choices.
     */
    @FXML
    public void initialize() {
        // ADMIN role is intentionally excluded — admin cannot self-register
        roleComboBox.setItems(FXCollections.observableArrayList(
                User.Role.DONOR,
                User.Role.SEEKER
        ));
        roleComboBox.setValue(User.Role.DONOR);
    }

    /**
     * Handles registration action by validating inputs and calling AuthService.
     */
    @FXML
    void handleRegister(ActionEvent event) {
        statusLabel.setText("");

        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        User.Role role = roleComboBox.getValue();

        try {
            // Register user via authentication service
            authService.register(username, password, email, role);

            // Output success and redirect to login screen
            Alert successAlert = new Alert(Alert.AlertType.INFORMATION, 
                "Account created successfully! Please sign in with your new credentials.", 
                ButtonType.OK);
            successAlert.setTitle("Registration Successful");
            successAlert.setHeaderText(null);
            successAlert.showAndWait();

            // Redirect back to login scene
            handleGoToLogin(null);

        } catch (ValidationException | AuthenticationException e) {
            statusLabel.setStyle("-fx-text-fill: #ff4d5a;");
            statusLabel.setText(e.getMessage());
        } catch (Exception e) {
            statusLabel.setStyle("-fx-text-fill: #ff4d5a;");
            statusLabel.setText("Database connectivity error occurred.");
        }
    }

    /**
     * Routes back to login scene.
     */
    @FXML
    void handleGoToLogin(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
            Stage stage = (Stage) registerButton.getScene().getWindow();
            Scene scene = stage.getScene();
            if (scene != null) {
                scene.setRoot(root);
            } else {
                stage.setScene(new Scene(root));
            }
            stage.setTitle("BloodLink - System Authentication");
            stage.show();
        } catch (IOException e) {
            System.err.println("[RegisterController] Navigation failed to load login view: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #e9c46a;");
            statusLabel.setText("Navigation failed: login.fxml layout is missing.");
        }
    }
}
