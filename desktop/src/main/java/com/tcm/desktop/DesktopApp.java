package com.tcm.desktop;

import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.util.Theme;
import javafx.application.Application;
import javafx.stage.Stage;

public class DesktopApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("TCM - Quản lý kiểm thử & sinh Test Case bằng AI");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setWidth(1320);
        stage.setHeight(820);
        Theme.install();   // ap stylesheet cho ca hop thoai/Alert
        Navigator.init(stage);
        Navigator.goTo(View.LOGIN);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
