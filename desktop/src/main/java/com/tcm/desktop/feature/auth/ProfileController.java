package com.tcm.desktop.feature.auth;

import com.tcm.common.dto.UserDto;
import com.tcm.desktop.api.UserApi;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import com.tcm.desktop.util.Vi;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.List;

/** TV1 - Thong tin ca nhan + doi mat khau (SRS 3.1). */
public class ProfileController {

    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField oldPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML
    private void initialize() {
        if (Session.user() != null) {
            show(Session.user());
        }
        FxAsync.run(UserApi::me, this::show);   // lay ban moi nhat tu server
    }

    private void show(UserDto user) {
        usernameLabel.setText(user.username());
        roleLabel.setText(Vi.label(user.role()));
        fullNameField.setText(user.fullName());
        emailField.setText(user.email());
    }

    @FXML
    private void saveProfile() {
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        if (fullName.isEmpty() || email.isEmpty()) {
            Alerts.error("Họ tên và email không được để trống");
            return;
        }
        FxAsync.run(() -> UserApi.updateMe(fullName, email), updated -> {
            Session.start(Session.token(), updated);
            // nap lai khung chinh de ten tren thanh tren cung cap nhat
            Navigator.goTo(View.MAIN);
            Navigator.goTo(View.PROFILE);
            Alerts.info("Đã cập nhật thông tin cá nhân");
        });
    }

    @FXML
    private void changePassword() {
        String oldPassword = oldPasswordField.getText();
        String newPassword = newPasswordField.getText();
        if (oldPassword.isEmpty()) {
            Alerts.error("Chưa nhập mật khẩu hiện tại");
            return;
        }
        List<String> errors = RegisterValidator.validateNewPassword(newPassword, confirmPasswordField.getText());
        if (!errors.isEmpty()) {
            Alerts.error(String.join("\n", errors));
            return;
        }
        FxAsync.run(() -> {
            UserApi.changePassword(oldPassword, newPassword);
            return null;
        }, ignored -> {
            oldPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            Alerts.info("Đổi mật khẩu thành công");
        });
    }
}
