package com.tcm.desktop.feature.auth;

import com.tcm.common.dto.CreateUserRequest;
import com.tcm.common.dto.TemporaryPasswordResponse;
import com.tcm.common.enums.Role;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.Vi;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/** TV1 - Dialog cua man hinh Quan ly tai khoan: tao tai khoan, hien mat khau tam (SRS 3.1). */
final class AccountDialogs {

    private AccountDialogs() {
    }

    /** Form tao tai khoan; nut "Tạo" chi dong dialog khi du lieu hop le. */
    static Optional<CreateUserRequest> createUser() {
        TextField username = new TextField();
        username.setPromptText("3-50 ký tự: chữ, số, '.', '_' hoặc '-'");
        TextField fullName = new TextField();
        TextField email = new TextField();
        ComboBox<Role> role = new ComboBox<>();
        Vi.fill(role, Role.class);
        role.setValue(Role.TESTER);
        role.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = grid();
        grid.addRow(0, new Label("Tên đăng nhập"), username);
        grid.addRow(1, new Label("Họ tên"), fullName);
        grid.addRow(2, new Label("Email"), email);
        grid.addRow(3, new Label("Vai trò"), role);
        Label hint = new Label("Hệ thống sẽ sinh mật khẩu tạm; thành viên phải đổi mật khẩu ở lần đăng nhập đầu.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        grid.add(hint, 0, 4, 2, 1);

        Dialog<CreateUserRequest> dialog = new Dialog<>();
        dialog.setTitle("Tạo tài khoản");
        dialog.setHeaderText("Tạo tài khoản mới");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.setText("Tạo");
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Hủy");
        ok.addEventFilter(ActionEvent.ACTION, e -> {
            List<String> errors = AccountValidator.validateNewAccount(username.getText(), email.getText(),
                    fullName.getText(), role.getValue());
            if (!errors.isEmpty()) {
                Alerts.error(String.join("\n", errors));
                e.consume();   // giu dialog mo de sua
            }
        });
        dialog.setResultConverter(b -> b == ButtonType.OK
                ? new CreateUserRequest(username.getText().trim(), email.getText().trim(),
                        fullName.getText().trim(), role.getValue())
                : null);
        username.requestFocus();
        return dialog.showAndWait();
    }

    /** Hien mat khau tam (chi co 1 lan) kem nut sao chep de Admin gui cho thanh vien. */
    static void showTemporaryPassword(String title, TemporaryPasswordResponse res) {
        TextField password = new TextField(res.temporaryPassword());
        password.setEditable(false);
        password.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 16px;");
        HBox.setHgrow(password, Priority.ALWAYS);
        Button copy = new Button("Sao chép");
        copy.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(res.temporaryPassword());
            Clipboard.getSystemClipboard().setContent(content);
            copy.setText("Đã sao chép ✓");
        });
        HBox row = new HBox(8, password, copy);

        Label info = new Label("Tài khoản: " + res.user().username() + " (" + res.user().fullName() + ")");
        Label warn = new Label("Mật khẩu tạm chỉ hiển thị MỘT lần. Hãy sao chép và gửi cho thành viên; "
                + "họ sẽ phải đổi mật khẩu ngay khi đăng nhập.");
        warn.setWrapText(true);
        warn.getStyleClass().add("muted");
        VBox box = new VBox(10, info, new Label("Mật khẩu tạm:"), row, warn);
        box.setPrefWidth(440);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Đóng");
        password.selectAll();
        dialog.showAndWait();
    }

    private static GridPane grid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints label = new ColumnConstraints();
        label.setMinWidth(110);
        ColumnConstraints field = new ColumnConstraints();
        field.setHgrow(Priority.ALWAYS);
        field.setPrefWidth(320);
        grid.getColumnConstraints().addAll(label, field);
        return grid;
    }
}
