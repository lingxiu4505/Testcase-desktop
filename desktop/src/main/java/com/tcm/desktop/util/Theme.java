package com.tcm.desktop.util;

import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;

import java.util.Map;
import java.util.Objects;

/**
 * Gan stylesheet cua ung dung cho MOI cua so (ca Alert, Dialog tao bang code),
 * de hop thoai cung giao dien voi man hinh chinh. Dong thoi doi chu cac nut mac dinh
 * cua JavaFX (Cancel, Yes, No...) sang tieng Viet.
 */
public final class Theme {

    public static final String CSS = Objects.requireNonNull(
            Theme.class.getResource("/com/tcm/desktop/css/app.css")).toExternalForm();

    /** Chu mac dinh (tieng Anh) cua cac ButtonType co san -> tieng Viet. */
    private static final Map<String, String> BUTTON_TEXT = Map.of(
            "Cancel", "Hủy",
            "Close", "Đóng",
            "Yes", "Có",
            "No", "Không",
            "Apply", "Áp dụng",
            "Finish", "Hoàn tất",
            "Next", "Tiếp",
            "Previous", "Quay lại");

    private Theme() {
    }

    /** Goi 1 lan khi khoi dong ung dung. */
    public static void install() {
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                for (Window w : change.getAddedSubList()) {
                    apply(w.getScene());
                    w.sceneProperty().addListener((obs, old, scene) -> apply(scene));
                }
            }
        });
    }

    public static void apply(Scene scene) {
        if (scene == null) {
            return;
        }
        if (!scene.getStylesheets().contains(CSS)) {
            scene.getStylesheets().add(CSS);
        }
        localizeButtons(scene);
    }

    /** Doi chu mac dinh cua nut sang tieng Viet; chu da tu dat (vd "Lưu") giu nguyen. */
    public static String viButton(String text) {
        return text == null ? null : BUTTON_TEXT.getOrDefault(text, text);
    }

    private static void localizeButtons(Scene scene) {
        // Dialog boc DialogPane trong 1 Pane goc -> tim theo style class.
        Node found = scene.getRoot() == null ? null : scene.getRoot().lookup(".dialog-pane");
        if (found instanceof DialogPane pane) {
            for (ButtonType bt : pane.getButtonTypes()) {
                if (pane.lookupButton(bt) instanceof Button b) {
                    b.setText(viButton(b.getText()));
                }
            }
        }
    }
}
