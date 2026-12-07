package com.tcm.desktop.feature.auth;

import com.tcm.desktop.api.AuthApi;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** TV1 - Dang nhap (SRS 3.1). */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    @FXML
    private void onLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();   // doc tren UI thread, khong doc trong background
        if (username.isEmpty() || password.isEmpty()) {
            Alerts.error("Vui long nhap ten dang nhap va mat khau");
            return;
        }
        FxAsync.run(
                () -> AuthApi.login(username, password),
                res -> {
                    Session.start(res.accessToken(), res.user());
                    Navigator.goTo(View.MAIN);
                    Navigator.goTo(View.PROJECTS);
                });
    }

    @FXML
    private void openRegister() {
        Navigator.goTo(View.REGISTER);
    }
}
