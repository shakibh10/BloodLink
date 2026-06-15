package com.bloodlink.app;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import java.net.URL;

public class FxmlTester {
    public static void main(String[] args) {
        // Initialize JavaFX toolkit to test FXMLLoader
        Platform.startup(() -> {
            try {
                System.out.println("Testing FXML load...");
                URL url = FxmlTester.class.getResource("/views/dashboard.fxml");
                if (url == null) {
                    System.out.println("URL is null! File not found.");
                } else {
                    System.out.println("URL: " + url);
                    Parent root = FXMLLoader.load(url);
                    System.out.println("FXML loaded successfully!");
                }
            } catch (Exception e) {
                System.out.println("Exception caught during load:");
                e.printStackTrace();
            } finally {
                Platform.exit();
            }
        });
    }
}
