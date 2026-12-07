package com.tcm.desktop.feature;

import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Khung chinh: thanh dieu huong trai + vung noi dung. */
public class MainController {

    @FXML private Label userLabel;

    @FXML
    private void initialize() {
        if (Session.user() != null) {
            userLabel.setText(Session.user().fullName() + " (" + Session.user().role() + ")");
        }
    }

    @FXML private void openProjects()     { Navigator.goTo(View.PROJECTS); }
    @FXML private void openRequirements() { Navigator.goTo(View.REQUIREMENTS); }
    @FXML private void openAiGenerate()   { Navigator.goTo(View.AI_GENERATE); }
    @FXML private void openTestCases()    { Navigator.goTo(View.TEST_CASES); }
    @FXML private void openTestRuns()     { Navigator.goTo(View.TEST_RUNS); }
    @FXML private void openBugs()         { Navigator.goTo(View.BUGS); }
    @FXML private void openDashboard()    { Navigator.goTo(View.DASHBOARD); }

    @FXML
    private void logout() {
        Session.clear();
        Navigator.goTo(View.LOGIN);
    }
}
