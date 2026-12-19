package com.tcm.desktop.feature;

import com.tcm.common.dto.ProjectDto;
import com.tcm.common.enums.Role;
import com.tcm.desktop.feature.auth.MenuAccess;
import com.tcm.desktop.navigation.Navigator;
import com.tcm.desktop.navigation.View;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Icons;
import com.tcm.desktop.util.Vi;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.util.Map;

/** Khung chinh: sidebar (to sang muc dang mo) + thanh tren cung (du an dang chon, nguoi dung). */
public class MainController {

    @FXML private Label userLabel;
    @FXML private Label roleLabel;
    @FXML private Label avatarLabel;
    @FXML private Label projectChip;
    @FXML private Label systemSection;
    @FXML private Button projectsButton;
    @FXML private Button requirementsButton;
    @FXML private Button aiGenerateButton;
    @FXML private Button testCasesButton;
    @FXML private Button testRunsButton;
    @FXML private Button bugsButton;
    @FXML private Button dashboardButton;
    @FXML private Button usersButton;
    @FXML private Button profileButton;
    @FXML private Button logoutButton;

    private Map<View, Button> navButtons;
    private final ChangeListener<View> viewListener = (obs, old, view) -> highlight(view);
    private final ChangeListener<ProjectDto> projectListener = (obs, old, p) -> showProject(p);

    @FXML
    private void initialize() {
        navButtons = Map.of(
                View.PROJECTS, projectsButton, View.REQUIREMENTS, requirementsButton,
                View.AI_GENERATE, aiGenerateButton, View.TEST_CASES, testCasesButton,
                View.TEST_RUNS, testRunsButton, View.BUGS, bugsButton,
                View.DASHBOARD, dashboardButton, View.USERS, usersButton);

        Icons.set(projectsButton, Icons.FOLDER);
        Icons.set(requirementsButton, Icons.DOCUMENT);
        Icons.set(aiGenerateButton, Icons.LIGHTNING);
        Icons.set(testCasesButton, Icons.CHECKLIST);
        Icons.set(testRunsButton, Icons.PLAY);
        Icons.set(bugsButton, Icons.BUG);
        Icons.set(dashboardButton, Icons.CHART);
        Icons.set(usersButton, Icons.PEOPLE);
        Icons.set(profileButton, Icons.CONTACT);
        Icons.set(logoutButton, Icons.SIGN_OUT);

        Role role = Session.user() == null ? null : Session.user().role();
        if (Session.user() != null) {
            userLabel.setText(Session.user().fullName());
            roleLabel.setText(Vi.label(role));
            avatarLabel.setText(initials(Session.user().fullName()));
        }
        show(aiGenerateButton, MenuAccess.canGenerateTestCases(role));
        show(testRunsButton, MenuAccess.canViewTestRuns(role));
        show(usersButton, MenuAccess.canManageUsers(role));
        show(systemSection, MenuAccess.canManageUsers(role));

        Navigator.currentViewProperty().addListener(viewListener);
        Session.currentProjectProperty().addListener(projectListener);
        // Go listener khi khung chinh bi thay (dang xuat) de tranh giu tham chieu cu
        projectsButton.sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null) {
                Navigator.currentViewProperty().removeListener(viewListener);
                Session.currentProjectProperty().removeListener(projectListener);
            }
        });
        showProject(Session.currentProject());
    }

    private void highlight(View view) {
        navButtons.forEach((v, b) -> {
            b.getStyleClass().remove("active");
            if (v == view) {
                b.getStyleClass().add("active");
            }
        });
    }

    private void showProject(ProjectDto p) {
        projectChip.getStyleClass().remove("empty");
        if (p == null) {
            projectChip.setText("Chưa chọn dự án - chọn ở màn hình Dự án");
            projectChip.getStyleClass().add("empty");
        } else {
            projectChip.setText("Dự án: " + p.code() + " · " + p.name());
        }
        Icons.set(projectChip, Icons.FOLDER);
    }

    /** Chu cai dau cua ho va ten (vd. "Vu Thi Linh" -> "VL"). */
    static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.strip().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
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
