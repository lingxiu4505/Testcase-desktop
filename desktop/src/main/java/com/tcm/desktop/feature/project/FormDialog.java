package com.tcm.desktop.feature.project;

import javafx.beans.binding.BooleanBinding;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.util.StringConverter;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Khung dialog form dung chung cho du an / module / phan cong:
 * luoi nhan-truong, nut Luu chi bat khi form hop le.
 */
final class FormDialog<R> {

    private final Dialog<R> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private int row;

    FormDialog(String title) {
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ((javafx.scene.control.Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText("Luu");
        ((javafx.scene.control.Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Huy");
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints label = new ColumnConstraints();
        label.setMinWidth(120);
        ColumnConstraints field = new ColumnConstraints();
        field.setHgrow(Priority.ALWAYS);
        field.setPrefWidth(340);
        grid.getColumnConstraints().addAll(label, field);
        dialog.getDialogPane().setContent(grid);
    }

    FormDialog<R> field(String label, Node control) {
        grid.add(new Label(label), 0, row);
        grid.add(control, 1, row);
        row++;
        return this;
    }

    /** Nut Luu bi vo hieu khi invalid = true. */
    FormDialog<R> disableSaveWhen(BooleanBinding invalid) {
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(invalid);
        return this;
    }

    Optional<R> show(Supplier<R> result) {
        dialog.setResultConverter(button -> button == ButtonType.OK ? result.get() : null);
        return dialog.showAndWait();
    }

    /** Hien thi item ComboBox bang ham tuy chon thay vi toString() cua record. */
    static <T> void labelWith(ComboBox<T> combo, Function<T, String> text) {
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : text.apply(item);
            }

            @Override
            public T fromString(String s) {
                return null;   // ComboBox khong cho go tay
            }
        });
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : text.apply(item));
            }
        });
    }
}
