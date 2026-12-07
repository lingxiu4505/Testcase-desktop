package com.tcm.desktop.feature;

import com.tcm.common.enums.Role;
import com.tcm.desktop.feature.auth.MenuAccess;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** Khung chinh: thanh dieu huong trai + vung noi dung. Muc menu an/hien theo vai tro. */
public class MainController {

    @FXML private Label userLabel;
    @FXML private Button aiGenerateButton;
    @FXML private Button testRunsButton;
    @FXML private Button usersButton;

    @FXML
    private void initialize() {
        Role role = Session.user() == null ? null : Session.user().role();
        if (Session.user() != null) {
            userLabel.setText(Session.user().fullName() + " (" + role + ")");
        }
        show(aiGenerateButton, MenuAccess.canGenerateTestCases(role));
        show(testRunsButton, MenuAccess.canRunTests(role));
        show(usersButton, MenuAccess.canManageUsers(role));
    }

    /** An han (managed=false) de khong de lai khoang trong tren sidebar. */
    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    @FXML private void openProjects()     { Navigator.goTo(View.PROJECTS); }
    @FXML private void openRequirements() { Navigator.goTo(View.REQUIREMENTS); }
    @FXML private void openAiGenerate()   { Navigator.goTo(View.AI_GENERATE); }
    @FXML private void openTestCases()    { Navigator.goTo(View.TEST_CASES); }
    @FXML private void openTestRuns()     { Navigator.goTo(View.TEST_RUNS); }
    @FXML private void openBugs()         { Navigator.goTo(View.BUGS); }
    @FXML private void openDashboard()    { Navigator.goTo(View.DASHBOARD); }
    @FXML private void openUsers()        { Navigator.goTo(View.USERS); }
    @FXML private void openProfile()      { Navigator.goTo(View.PROFILE); }

    @FXML
    private void logout() {
        Session.clear();
        Navigator.goTo(View.LOGIN);
    }
}
