package com.tcm.desktop.util;

import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.stage.Window;

import java.util.Objects;

/**
 * Gan stylesheet cua ung dung cho MOI cua so (ca Alert, Dialog tao bang code),
 * de hop thoai cung giao dien voi man hinh chinh.
 */
public final class Theme {

    public static final String CSS = Objects.requireNonNull(
            Theme.class.getResource("/com/tcm/desktop/css/app.css")).toExternalForm();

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
        if (scene != null && !scene.getStylesheets().contains(CSS)) {
            scene.getStylesheets().add(CSS);
        }
    }
}
