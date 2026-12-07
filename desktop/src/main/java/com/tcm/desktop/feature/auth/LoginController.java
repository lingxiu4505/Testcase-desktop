package com.tcm.desktop.feature.auth;

import com.tcm.desktop.api.AuthApi;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** TV1 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    @FXML
    private void onLogin() {
        FxAsync.run(
                () -> AuthApi.login(usernameField.getText().trim(), passwordField.getText()),
                res -> {
                    Session.start(res.accessToken(), res.user());
                    Navigator.goTo(View.MAIN);
                    Navigator.goTo(View.PROJECTS);
                });
    }

    // TODO(TV1): man hinh dang ky (AuthApi.register)
}
