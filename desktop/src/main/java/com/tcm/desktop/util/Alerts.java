package com.tcm.desktop.util;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;

/** Hộp thoại thông báo dùng chung, tiêu đề và nút bằng tiếng Việt. */
public final class Alerts {
    private Alerts() {
    }

    public static void error(String message) {
        create(Alert.AlertType.ERROR, "Lỗi", message, ButtonType.OK).showAndWait();
    }

    public static void info(String message) {
        create(Alert.AlertType.INFORMATION, "Thông báo", message, ButtonType.OK).showAndWait();
    }

    public static boolean confirm(String message) {
        return create(Alert.AlertType.CONFIRMATION, "Xác nhận", message, ButtonType.OK, ButtonType.CANCEL)
                .showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private static Alert create(Alert.AlertType type, String title, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.setTitle(title);
        alert.setHeaderText(title);
        for (ButtonType bt : buttons) {
            if (alert.getDialogPane().lookupButton(bt) instanceof Button b) {
                b.setText(Theme.viButton(b.getText()));
            }
        }
        return alert;
    }
}
