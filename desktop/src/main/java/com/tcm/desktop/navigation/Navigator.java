package com.tcm.desktop.navigation;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

public final class Navigator {

    private static Stage stage;
    private static BorderPane mainLayout;

    private Navigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    public static void goTo(View view) {
        Parent root = load(view);
        if (view.inMainContent()) {
            if (mainLayout == null) {
                goTo(View.MAIN);
            }
            mainLayout.setCenter(root);
            return;
        }
        if (view == View.MAIN) {
            mainLayout = (BorderPane) root;
        } else {
            mainLayout = null;
        }
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Objects.requireNonNull(
                Navigator.class.getResource("/com/tcm/desktop/css/app.css")).toExternalForm());
        stage.setScene(scene);
    }

    private static Parent load(View view) {
        try {
            return FXMLLoader.load(Objects.requireNonNull(Navigator.class.getResource(view.fxml()),
                    "Không tìm thấy " + view.fxml()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
