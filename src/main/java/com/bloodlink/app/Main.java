package com.bloodlink.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Main entry point for the BloodLink – Emergency Blood Donor Matching System.
 * <p>
 * Bootstraps the JavaFX runtime and loads the Login screen as the initial view.
 * All subsequent navigation is handled by individual FXML controllers.
 * </p>
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {
        // Load the Login FXML as the first view
        Parent root = FXMLLoader.load(
                getClass().getResource("/views/login.fxml"));

        Scene scene = new Scene(root);

        primaryStage.setTitle("BloodLink – Emergency Blood Donor Matching System");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.show();

        System.out.println("[Main] BloodLink application started successfully.");
    }

    public static void main(String[] args) {
        launch(args);
    }
}

