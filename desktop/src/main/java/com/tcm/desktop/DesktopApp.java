package com.tcm.desktop;

import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import javafx.application.Application;
import javafx.stage.Stage;

public class DesktopApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("TCM - Quan ly kiem thu & sinh Test Case bang AI");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        Navigator.init(stage);
        Navigator.goTo(View.LOGIN);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
