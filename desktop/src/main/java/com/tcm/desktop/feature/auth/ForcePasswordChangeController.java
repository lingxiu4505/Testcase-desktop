package com.tcm.desktop.feature.auth;

import com.tcm.desktop.api.UserApi;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;

import java.util.List;

/**
 * TV1 - Doi mat khau bat buoc (SRS 3.1, NFR03): dang nhap bang mat khau tam (Admin cap / dat lai)
 * thi backend chan moi API khac -> chuyen thang toi man hinh nay, doi xong moi vao man hinh chinh.
 */
public class ForcePasswordChangeController {

    @FXML private Label greetingLabel;
    @FXML private PasswordField oldPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML
    private void initialize() {
        if (Session.user() != null) {
            greetingLabel.setText("Xin chào " + Session.user().fullName() + ". Bạn đang dùng mật khẩu tạm do Admin "
                    + "cấp - hãy đặt mật khẩu mới trước khi sử dụng hệ thống.");
        }
    }

    @FXML
    private void changePassword() {
        String oldPassword = oldPasswordField.getText();
        String newPassword = newPasswordField.getText();
        if (oldPassword.isEmpty()) {
            Alerts.error("Chưa nhập mật khẩu tạm");
            return;
        }
        List<String> errors = AccountValidator.validateNewPassword(newPassword, confirmPasswordField.getText());
        if (!errors.isEmpty()) {
            Alerts.error(String.join("\n", errors));
            return;
        }
        FxAsync.run(() -> {
            UserApi.changePassword(oldPassword, newPassword);
            return UserApi.me();   // doi xong backend tat co mustChangePassword -> lay lai thong tin moi
        }, me -> {
            Session.start(Session.token(), me);
            Navigator.goTo(View.MAIN);
            Navigator.goTo(View.PROJECTS);
            Alerts.info("Đổi mật khẩu thành công. Chào mừng " + me.fullName() + "!");
        });
    }

    @FXML
    private void logout() {
        Session.clear();
        Navigator.goTo(View.LOGIN);
    }
}
