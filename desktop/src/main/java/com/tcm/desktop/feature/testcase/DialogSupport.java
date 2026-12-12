package com.tcm.desktop.feature.testcase;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.List;
import java.util.function.Supplier;

/** Tien ich dung chung cho hop thoai cua man hinh Test Case va Test Run (TV3). */
public final class DialogSupport {

    private DialogSupport() {
    }

    /** Them nut OK (doi nhan) + Huy. */
    public static void okCancel(Dialog<?> dialog, String okText) {
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText(okText);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Hủy");
    }

    /** Chan nut OK khi form loi va hien loi ngay tren hop thoai (khong dong hop thoai). */
    public static void blockOkWhenInvalid(Dialog<?> dialog, Label errors, Supplier<List<String>> validator) {
        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, e -> {
            List<String> problems = validator.get();
            if (!problems.isEmpty()) {
                errors.setText(String.join("\n", problems));
                e.consume();
            }
        });
    }

    public static Label errorLabel() {
        Label errors = new Label();
        errors.setStyle("-fx-text-fill: #b91c1c;");
        errors.setWrapText(true);
        return errors;
    }

    public static <T> ComboBox<Choice<T>> combo(List<Choice<T>> choices, T selected) {
        ComboBox<Choice<T>> combo = new ComboBox<>();
        combo.getItems().setAll(choices);
        combo.setValue(Choice.find(choices, selected));
        combo.setMaxWidth(Double.MAX_VALUE);
        return combo;
    }

    public static <T> T value(ComboBox<Choice<T>> combo) {
        return combo.getValue() == null ? null : combo.getValue().value();
    }

    public static TextArea area(String text, int rows) {
        TextArea area = new TextArea(text == null ? "" : text);
        area.setWrapText(true);
        area.setPrefRowCount(rows);
        return area;
    }

    /** Luoi 2 cot nhan - truong, cot truong gian theo chieu ngang. */
    public static GridPane form() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(6));
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(130);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, fields);
        return grid;
    }

    public static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
