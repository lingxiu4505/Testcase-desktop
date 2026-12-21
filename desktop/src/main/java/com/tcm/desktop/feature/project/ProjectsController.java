package com.tcm.desktop.feature.project;

import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestAssignmentDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.AssignmentStatus;
import com.tcm.desktop.api.ProjectApi;
import com.tcm.desktop.api.UserApi;
import com.tcm.desktop.feature.auth.MenuAccess;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import com.tcm.desktop.util.Vi;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * TV1 - Quan ly du an (SRS 3.2): danh sach du an; chon 1 du an de lam viec (Session.currentProject)
 * va quan ly thanh vien, cay module, phan cong nhiem vu. Nut quan ly chi hien voi PM/Admin.
 */
public class ProjectsController {

    // ---------- du an
    @FXML private HBox projectActions;
    @FXML private Button editProjectButton;
    @FXML private Button deleteProjectButton;
    @FXML private TableView<ProjectDto> table;
    @FXML private TableColumn<ProjectDto, String> codeCol;
    @FXML private TableColumn<ProjectDto, String> nameCol;
    @FXML private TableColumn<ProjectDto, String> statusCol;
    @FXML private TableColumn<ProjectDto, String> startCol;
    @FXML private TableColumn<ProjectDto, String> endCol;
    @FXML private TabPane detailTabs;

    // ---------- thanh vien
    @FXML private HBox memberActions;
    @FXML private ComboBox<UserDto> userCombo;
    @FXML private Button removeMemberButton;
    @FXML private TableView<UserDto> memberTable;
    @FXML private TableColumn<UserDto, String> memberUsernameCol;
    @FXML private TableColumn<UserDto, String> memberNameCol;
    @FXML private TableColumn<UserDto, String> memberEmailCol;
    @FXML private TableColumn<UserDto, String> memberRoleCol;

    // ---------- module
    @FXML private HBox moduleActions;
    @FXML private Button addChildModuleButton;
    @FXML private Button editModuleButton;
    @FXML private Button deleteModuleButton;
    @FXML private TreeView<ModuleDto> moduleTree;

    // ---------- phan cong
    @FXML private HBox assignmentActions;
    @FXML private Button editAssignmentButton;
    @FXML private Button deleteAssignmentButton;
    @FXML private ComboBox<AssignmentStatus> assignmentStatusCombo;
    @FXML private Button updateStatusButton;
    @FXML private Label progressLabel;
    @FXML private TableView<TestAssignmentDto> assignmentTable;
    @FXML private TableColumn<TestAssignmentDto, String> taTitleCol;
    @FXML private TableColumn<TestAssignmentDto, String> taAssigneeCol;
    @FXML private TableColumn<TestAssignmentDto, String> taModuleCol;
    @FXML private TableColumn<TestAssignmentDto, String> taDueCol;
    @FXML private TableColumn<TestAssignmentDto, String> taStatusCol;

    private final boolean canManage = Session.user() != null && MenuAccess.canManageProjects(Session.user().role());
    private List<ModuleDto> modules = List.of();
    private List<UserDto> allUsers = List.of();

    @FXML
    private void initialize() {
        setUpProjectTable();
        setUpMemberTable();
        setUpModuleTree();
        setUpAssignmentTable();

        show(projectActions, canManage);
        show(memberActions, canManage);
        show(moduleActions, canManage);
        show(assignmentActions, canManage);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> onProjectSelected(selected));
        // Dat lai giao dien chi tiet nhung GIU du an dang chon: refresh() se chon lai dong do.
        // (Truoc day goi onProjectSelected(null) xoa luon du an trong Session moi khi mo man hinh nay.)
        ProjectDto remembered = Session.currentProject();
        onProjectSelected(null);
        Session.selectProject(remembered);
        if (canManage) {
            // GET /users chi danh cho Admin/PM - dung de chon thanh vien
            FxAsync.run(UserApi::list, users -> {
                allUsers = users;
                refreshUserCombo();
            });
        }
        refresh();
    }

    // =================================================================== du an

    @FXML
    private void refresh() {
        Long selectedId = selectedProject() == null ? null : selectedProject().id();
        Long sessionId = Session.currentProject() == null ? null : Session.currentProject().id();
        Long keep = selectedId != null ? selectedId : sessionId;
        FxAsync.run(ProjectApi::list, projects -> {
            table.getItems().setAll(projects);
            selectById(table, keep, ProjectDto::id);
        });
    }

    @FXML
    private void addProject() {
        ProjectDialogs.project(null).ifPresent(dto -> FxAsync.run(() -> ProjectApi.create(dto), created -> {
            table.getItems().add(created);
            table.getSelectionModel().select(created);
        }));
    }

    @FXML
    private void editProject() {
        ProjectDto current = selectedProject();
        if (current == null) {
            return;
        }
        ProjectDialogs.project(current).ifPresent(dto -> FxAsync.run(() -> ProjectApi.update(current.id(), dto),
                updated -> {
                    table.getItems().set(table.getItems().indexOf(current), updated);
                    table.getSelectionModel().select(updated);
                }));
    }

    @FXML
    private void deleteProject() {
        ProjectDto current = selectedProject();
        if (current == null || !Alerts.confirm("Xóa dự án '" + current.name() + "'?\n"
                + "Toàn bộ module, yêu cầu, Test Case, Test Run, Bug của dự án sẽ bị xóa theo.")) {
            return;
        }
        FxAsync.run(() -> {
            ProjectApi.delete(current.id());
            return null;
        }, ignored -> table.getItems().remove(current));
    }

    private void onProjectSelected(ProjectDto project) {
        Session.selectProject(project);
        boolean none = project == null;
        editProjectButton.setDisable(none);
        deleteProjectButton.setDisable(none);
        detailTabs.setDisable(none);
        if (none) {
            memberTable.getItems().clear();
            modules = List.of();
            renderModules();
            assignmentTable.getItems().clear();
            updateProgress();
            return;
        }
        loadMembers(project.id());
        loadModules(project.id());
        loadAssignments(project.id());
    }

    private void setUpProjectTable() {
        codeCol.setCellValueFactory(c -> text(c.getValue().code()));
        nameCol.setCellValueFactory(c -> text(c.getValue().name()));
        statusCol.setCellValueFactory(c -> text(c.getValue().status()));
        startCol.setCellValueFactory(c -> new SimpleStringProperty(ProjectDates.format(c.getValue().startDate())));
        endCol.setCellValueFactory(c -> new SimpleStringProperty(ProjectDates.format(c.getValue().endDate())));
    }

    // =================================================================== thanh vien

    private void setUpMemberTable() {
        memberUsernameCol.setCellValueFactory(c -> text(c.getValue().username()));
        memberNameCol.setCellValueFactory(c -> text(c.getValue().fullName()));
        memberEmailCol.setCellValueFactory(c -> text(c.getValue().email()));
        memberRoleCol.setCellValueFactory(c -> text(c.getValue().role()));
        FormDialog.labelWith(userCombo, u -> u.fullName() + " (" + u.username() + ", " + Vi.label(u.role()) + ")");
        removeMemberButton.disableProperty().bind(memberTable.getSelectionModel().selectedItemProperty().isNull());
    }

    private void loadMembers(long projectId) {
        FxAsync.run(() -> ProjectApi.members(projectId), members -> {
            if (isStillSelected(projectId)) {
                memberTable.getItems().setAll(members);
                refreshUserCombo();
            }
        });
    }

    /** Combo chi gom tai khoan dang hoat dong va chua la thanh vien. */
    private void refreshUserCombo() {
        Set<Long> memberIds = memberTable.getItems().stream().map(UserDto::id).collect(Collectors.toSet());
        userCombo.getItems().setAll(allUsers.stream()
                .filter(u -> u.active() && !memberIds.contains(u.id()))
                .toList());
    }

    @FXML
    private void addMember() {
        ProjectDto project = selectedProject();
        UserDto user = userCombo.getValue();
        if (project == null || user == null) {
            return;
        }
        FxAsync.run(() -> {
            ProjectApi.addMember(project.id(), user.id());
            return null;
        }, ignored -> {
            userCombo.setValue(null);
            loadMembers(project.id());
        });
    }

    @FXML
    private void removeMember() {
        ProjectDto project = selectedProject();
        UserDto user = memberTable.getSelectionModel().getSelectedItem();
        if (project == null || user == null
                || !Alerts.confirm("Xóa '" + user.fullName() + "' khỏi dự án '" + project.name() + "'?")) {
            return;
        }
        FxAsync.run(() -> {
            ProjectApi.removeMember(project.id(), user.id());
            return null;
        }, ignored -> loadMembers(project.id()));
    }

    // =================================================================== module

    private void setUpModuleTree() {
        moduleTree.setRoot(new TreeItem<>());
        moduleTree.setCellFactory(tv -> new TreeCell<>() {
            @Override
            protected void updateItem(ModuleDto item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.name());
            }
        });
        var noModule = moduleTree.getSelectionModel().selectedItemProperty().isNull();
        addChildModuleButton.disableProperty().bind(noModule);
        editModuleButton.disableProperty().bind(noModule);
        deleteModuleButton.disableProperty().bind(noModule);
    }

    private void loadModules(long projectId) {
        FxAsync.run(() -> ProjectApi.modules(projectId), list -> {
            if (isStillSelected(projectId)) {
                modules = list;
                renderModules();
            }
        });
    }

    private void renderModules() {
        ModuleTree tree = new ModuleTree(modules);
        TreeItem<ModuleDto> root = new TreeItem<>();
        tree.roots().forEach(m -> root.getChildren().add(toTreeItem(tree, m)));
        moduleTree.setRoot(root);
    }

    private TreeItem<ModuleDto> toTreeItem(ModuleTree tree, ModuleDto module) {
        TreeItem<ModuleDto> item = new TreeItem<>(module);
        item.setExpanded(true);
        tree.children(module.id()).forEach(c -> item.getChildren().add(toTreeItem(tree, c)));
        return item;
    }

    private ModuleDto selectedModule() {
        TreeItem<ModuleDto> item = moduleTree.getSelectionModel().getSelectedItem();
        return item == null ? null : item.getValue();
    }

    @FXML
    private void addRootModule() {
        saveNewModule(null);
    }

    @FXML
    private void addChildModule() {
        saveNewModule(selectedModule());
    }

    private void saveNewModule(ModuleDto parent) {
        ProjectDto project = selectedProject();
        if (project == null) {
            return;
        }
        ProjectDialogs.module(null, modules, parent).ifPresent(dto ->
                FxAsync.run(() -> ProjectApi.createModule(project.id(), dto), created -> loadModules(project.id())));
    }

    @FXML
    private void editModule() {
        ProjectDto project = selectedProject();
        ModuleDto current = selectedModule();
        if (project == null || current == null) {
            return;
        }
        ProjectDialogs.module(current, modules, null).ifPresent(dto ->
                FxAsync.run(() -> ProjectApi.updateModule(project.id(), current.id(), dto),
                        updated -> loadModules(project.id())));
    }

    @FXML
    private void deleteModule() {
        ProjectDto project = selectedProject();
        ModuleDto current = selectedModule();
        if (project == null || current == null || !Alerts.confirm("Xóa module '" + current.name() + "'?")) {
            return;
        }
        FxAsync.run(() -> {
            ProjectApi.deleteModule(project.id(), current.id());
            return null;
        }, ignored -> loadModules(project.id()));
    }

    // =================================================================== phan cong

    private void setUpAssignmentTable() {
        taTitleCol.setCellValueFactory(c -> text(c.getValue().title()));
        taAssigneeCol.setCellValueFactory(c -> text(c.getValue().assigneeName()));
        taModuleCol.setCellValueFactory(c -> text(c.getValue().moduleName()));
        taDueCol.setCellValueFactory(c -> new SimpleStringProperty(ProjectDates.format(c.getValue().dueDate())));
        taStatusCol.setCellValueFactory(c -> text(c.getValue().status()));
        Vi.fill(assignmentStatusCombo, AssignmentStatus.class);

        var none = assignmentTable.getSelectionModel().selectedItemProperty().isNull();
        editAssignmentButton.disableProperty().bind(none);
        deleteAssignmentButton.disableProperty().bind(none);
        assignmentTable.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            assignmentStatusCombo.setValue(a == null ? null : a.status());
            // nguoi duoc giao tu cap nhat tien do; PM/Admin cap nhat duoc moi nhiem vu
            boolean allowed = a != null && (canManage || isMine(a));
            assignmentStatusCombo.setDisable(!allowed);
            updateStatusButton.setDisable(!allowed);
        });
        assignmentStatusCombo.setDisable(true);
        updateStatusButton.setDisable(true);
    }

    private void loadAssignments(long projectId) {
        FxAsync.run(() -> ProjectApi.assignments(projectId), list -> {
            if (isStillSelected(projectId)) {
                Long keep = assignmentTable.getSelectionModel().getSelectedItem() == null
                        ? null : assignmentTable.getSelectionModel().getSelectedItem().id();
                assignmentTable.getItems().setAll(list);
                selectById(assignmentTable, keep, TestAssignmentDto::id);
                updateProgress();
            }
        });
    }

    /** Theo doi tien do (SRS 3.2): so nhiem vu hoan thanh / tong, so nhiem vu qua han. */
    private void updateProgress() {
        List<TestAssignmentDto> all = assignmentTable.getItems();
        if (all.isEmpty()) {
            progressLabel.setText("");
            return;
        }
        long done = all.stream().filter(a -> a.status() == AssignmentStatus.DONE).count();
        long overdue = all.stream().filter(a -> a.status() != AssignmentStatus.DONE && a.dueDate() != null
                && a.dueDate().isBefore(LocalDate.now())).count();
        progressLabel.setText(String.format("Tiến độ: %d/%d nhiệm vụ hoàn thành (%d%%)%s",
                done, all.size(), done * 100 / all.size(), overdue > 0 ? " - " + overdue + " nhiệm vụ quá hạn" : ""));
    }

    @FXML
    private void addAssignment() {
        ProjectDto project = selectedProject();
        if (project == null) {
            return;
        }
        ProjectDialogs.assignment(null, memberTable.getItems(), modules).ifPresent(dto ->
                FxAsync.run(() -> ProjectApi.createAssignment(project.id(), dto),
                        created -> loadAssignments(project.id())));
    }

    @FXML
    private void editAssignment() {
        ProjectDto project = selectedProject();
        TestAssignmentDto current = assignmentTable.getSelectionModel().getSelectedItem();
        if (project == null || current == null) {
            return;
        }
        ProjectDialogs.assignment(current, memberTable.getItems(), modules).ifPresent(dto ->
                FxAsync.run(() -> ProjectApi.updateAssignment(project.id(), current.id(), dto),
                        updated -> loadAssignments(project.id())));
    }

    @FXML
    private void updateAssignmentStatus() {
        ProjectDto project = selectedProject();
        TestAssignmentDto current = assignmentTable.getSelectionModel().getSelectedItem();
        AssignmentStatus status = assignmentStatusCombo.getValue();
        if (project == null || current == null || status == null || status == current.status()) {
            return;
        }
        FxAsync.run(() -> ProjectApi.updateAssignmentStatus(project.id(), current.id(), status),
                updated -> loadAssignments(project.id()));
    }

    @FXML
    private void deleteAssignment() {
        ProjectDto project = selectedProject();
        TestAssignmentDto current = assignmentTable.getSelectionModel().getSelectedItem();
        if (project == null || current == null || !Alerts.confirm("Xóa nhiệm vụ '" + current.title() + "'?")) {
            return;
        }
        FxAsync.run(() -> {
            ProjectApi.deleteAssignment(project.id(), current.id());
            return null;
        }, ignored -> loadAssignments(project.id()));
    }

    private boolean isMine(TestAssignmentDto a) {
        return Session.user() != null && Objects.equals(a.assigneeId(), Session.user().id());
    }

    // =================================================================== tien ich

    private ProjectDto selectedProject() {
        return table.getSelectionModel().getSelectedItem();
    }

    /** Ket qua tra ve muon (nguoi dung da chon du an khac) thi bo qua. */
    private boolean isStillSelected(long projectId) {
        return selectedProject() != null && selectedProject().id() == projectId;
    }

    private static <T> void selectById(TableView<T> view, Long id, Function<T, Long> idOf) {
        if (id == null) {
            return;
        }
        view.getItems().stream().filter(item -> id.equals(idOf.apply(item))).findFirst()
                .ifPresent(item -> view.getSelectionModel().select(item));
    }

    private static SimpleStringProperty text(Object value) {
        return new SimpleStringProperty(Vi.label(value));
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}
