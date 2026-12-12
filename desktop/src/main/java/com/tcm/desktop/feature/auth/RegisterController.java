package com.tcm.desktop.feature.auth;

import com.tcm.common.dto.RegisterRequest;
import com.tcm.desktop.api.AuthApi;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.List;

/** TV1 - Dang ky tai khoan (SRS 3.1). Dang ky xong dang nhap luon bang token tra ve. */
public class RegisterController {

    @FXML private TextField usernameField;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;

    @FXML
    private void onRegister() {
        List<String> errors = RegisterValidator.validate(usernameField.getText(), emailField.getText(),
                fullNameField.getText(), passwordField.getText(), confirmField.getText());
        if (!errors.isEmpty()) {
            Alerts.error(String.join("\n", errors));
            return;
        }
        RegisterRequest req = new RegisterRequest(usernameField.getText().trim(), emailField.getText().trim(),
                passwordField.getText(), fullNameField.getText().trim());
        FxAsync.run(() -> AuthApi.register(req), res -> {
            Session.start(res.accessToken(), res.user());
            Navigator.goTo(View.MAIN);
            Navigator.goTo(View.PROJECTS);
            Alerts.info("Đăng ký thành công. Chào mừng " + res.user().fullName() + "!");
        });
    }

    @FXML
    private void backToLogin() {
        Navigator.goTo(View.LOGIN);
    }
}
