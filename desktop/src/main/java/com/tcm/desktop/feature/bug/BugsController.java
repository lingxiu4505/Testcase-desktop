package com.tcm.desktop.feature.bug;

import com.tcm.common.dto.AttachmentDto;
import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.BugHistoryDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.Severity;
import com.tcm.desktop.api.ApiException;
import com.tcm.desktop.api.BugApi;
import com.tcm.desktop.api.ProjectApi;
import com.tcm.desktop.feature.bug.BugDialogs.Choice;
import com.tcm.desktop.feature.testrun.EvidenceFiles;
import com.tcm.desktop.feature.testrun.EvidenceViewer;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import com.tcm.desktop.util.Vi;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** TV4 - Bug tracking, vong doi trang thai (SRS 3.7) */
public class BugsController {

    /** Lua chon trong bo loc; value null = tat ca. */
    private record FilterOption<T>(T value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    @FXML private Label titleLabel;
    @FXML private ComboBox<FilterOption<BugStatus>> statusFilter;
    @FXML private ComboBox<FilterOption<Severity>> severityFilter;
    @FXML private CheckBox mineOnly;
    @FXML private TextField searchField;
    @FXML private Button createButton;
    @FXML private Button editButton;
    @FXML private Button assignButton;
    @FXML private TableView<BugDto> table;
    @FXML private TableColumn<BugDto, String> codeCol;
    @FXML private TableColumn<BugDto, String> titleCol;
    @FXML private TableColumn<BugDto, String> severityCol;
    @FXML private TableColumn<BugDto, String> priorityCol;
    @FXML private TableColumn<BugDto, String> statusCol;
    @FXML private TableColumn<BugDto, String> assigneeCol;
    @FXML private TableColumn<BugDto, String> testCaseCol;
    @FXML private TableColumn<BugDto, String> reporterCol;
    @FXML private Label selectedLabel;
    @FXML private HBox transitionButtons;
    @FXML private TextArea detailArea;
    @FXML private TableView<BugHistoryDto> historyTable;
    @FXML private TableColumn<BugHistoryDto, String> histTimeCol;
    @FXML private TableColumn<BugHistoryDto, String> histFromCol;
    @FXML private TableColumn<BugHistoryDto, String> histToCol;
    @FXML private TableColumn<BugHistoryDto, String> histByCol;
    @FXML private TableColumn<BugHistoryDto, String> histCommentCol;
    @FXML private ListView<AttachmentDto> attachmentList;
    @FXML private Button attachButton;
    @FXML private StackPane attachButtonHolder;
    @FXML private Button deleteAttachmentButton;
    @FXML private StackPane deleteAttachmentHolder;
    private boolean deletingAttachment;
    @FXML private ImageView preview;
    @FXML private Label statusLabel;

    private final ObservableList<BugDto> items = FXCollections.observableArrayList();
    private final FilteredList<BugDto> filtered = new FilteredList<>(items);
    private Map<Long, String> userNames = Map.of();
    private List<UserDto> developers = List.of();
    private Map<Long, String> testCaseCodes = Map.of();
    private List<Choice> testCaseChoices = List.of(new Choice(null, "(Không gắn Test Case)"));

    @FXML
    private void initialize() {
        codeCol.setCellValueFactory(c -> text(c.getValue().code()));
        titleCol.setCellValueFactory(c -> text(c.getValue().title()));
        severityCol.setCellValueFactory(c -> text(name(c.getValue().severity())));
        priorityCol.setCellValueFactory(c -> text(name(c.getValue().priority())));
        statusCol.setCellValueFactory(c -> text(BugLabels.status(c.getValue().status())));
        assigneeCol.setCellValueFactory(c -> text(userName(c.getValue().assigneeId())));
        testCaseCol.setCellValueFactory(c -> text(testCaseLabel(c.getValue().testCaseId())));
        reporterCol.setCellValueFactory(c -> text(userName(c.getValue().reporterId())));
        table.setItems(filtered);
        table.setRowFactory(tv -> {
            TableRow<BugDto> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && !editButton.isDisabled()) {
                    onEdit();
                }
            });
            return row;
        });

        histTimeCol.setCellValueFactory(c -> text(c.getValue().changedAt() == null ? ""
                : TIME.format(c.getValue().changedAt())));
        histFromCol.setCellValueFactory(c -> text(BugLabels.status(c.getValue().fromStatus())));
        histToCol.setCellValueFactory(c -> text(BugLabels.status(c.getValue().toStatus())));
        histByCol.setCellValueFactory(c -> text(c.getValue().changedByName()));
        histCommentCol.setCellValueFactory(c -> text(c.getValue().comment()));

        EvidenceViewer.install(attachmentList, statusLabel::setText);
        attachmentList.getSelectionModel().selectedItemProperty().addListener((obs, o, a) -> {
            lockDeleteAttachment(a);
            showEvidence(a);
        });
        lockDeleteAttachment(null);

        List<FilterOption<BugStatus>> statuses = new ArrayList<>();
        statuses.add(new FilterOption<>(null, "(Tất cả)"));
        for (BugStatus s : BugStatus.values()) {
            statuses.add(new FilterOption<>(s, BugLabels.status(s)));
        }
        statusFilter.getItems().setAll(statuses);
        statusFilter.getSelectionModel().selectFirst();
        List<FilterOption<Severity>> severities = new ArrayList<>();
        severities.add(new FilterOption<>(null, "(Tất cả)"));
        for (Severity s : Severity.values()) {
            severities.add(new FilterOption<>(s, Vi.label(s)));
        }
        severityFilter.getItems().setAll(severities);
        severityFilter.getSelectionModel().selectFirst();
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilter());
        severityFilter.valueProperty().addListener((obs, o, n) -> applyFilter());
        mineOnly.selectedProperty().addListener((obs, o, n) -> applyFilter());
        searchField.textProperty().addListener((obs, o, n) -> applyFilter());
        mineOnly.setVisible(Session.hasRole(Role.DEVELOPER));
        mineOnly.setManaged(mineOnly.isVisible());

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, bug) -> showSelected(bug));
        createButton.setVisible(BugActions.canCreate(role()));
        createButton.setManaged(createButton.isVisible());
        showSelected(null);

        ProjectDto project = Session.currentProject();
        if (project == null) {
            titleLabel.setText("Quản lý lỗi - hãy chọn dự án ở màn hình Dự án");
            statusLabel.setText("Chưa chọn dự án");
            createButton.setDisable(true);
            return;
        }
        titleLabel.setText("Quản lý lỗi - " + project.name());
        loadLookups(project.id());
        refresh();
    }

    // ------------------------------------------------------------------ Nap du lieu

    @FXML
    private void refresh() {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        statusLabel.setText("Đang tải...");
        FxAsync.run(() -> BugApi.list(projectId), list -> {
            Long selectedId = selectedId();
            items.setAll(list);
            statusLabel.setText(list.size() + " lỗi");
            reselect(selectedId);
        });
    }

    /** Ten thanh vien, danh sach Developer, ma Test Case de hien thi va chon. */
    private void loadLookups(long projectId) {
        FxAsync.run(() -> ProjectApi.members(projectId), members -> {
            Map<Long, String> names = new HashMap<>();
            members.forEach(u -> names.put(u.id(), u.fullName()));
            userNames = names;
            developers = members.stream().filter(u -> u.role() == Role.DEVELOPER && u.active()).toList();
            table.refresh();
            showSelected(table.getSelectionModel().getSelectedItem());
        });
        // Test Case thuoc mang TV3: loi khi tai thi chi mat phan hien ma / chon Test Case, khong bao loi
        FxAsync.run(() -> {
            try {
                return BugApi.testCases(projectId);
            } catch (ApiException e) {
                return List.<TestCaseDto>of();
            }
        }, cases -> {
            Map<Long, String> codes = new HashMap<>();
            List<Choice> choices = new ArrayList<>();
            choices.add(new Choice(null, "(Không gắn Test Case)"));
            for (TestCaseDto tc : cases) {
                codes.put(tc.id(), tc.code());
                String status = tc.status() == null ? "" : " [" + tc.status() + "]";
                choices.add(new Choice(tc.id(), tc.code() + " - " + tc.name() + status));
            }
            testCaseCodes = codes;
            testCaseChoices = choices;
            table.refresh();
        });
    }

    // ------------------------------------------------------------------ Thao tac

    @FXML
    private void onCreate() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        BugDialogs.edit(null, testCaseChoices, null).ifPresent(dto ->
                FxAsync.run(() -> BugApi.create(projectId, dto), saved -> {
                    items.add(0, saved);
                    table.getSelectionModel().select(saved);
                    statusLabel.setText("Đã tạo lỗi " + saved.code());
                }));
    }

    @FXML
    private void onEdit() {
        Long projectId = requireProject();
        BugDto bug = table.getSelectionModel().getSelectedItem();
        if (projectId == null || bug == null) {
            return;
        }
        BugDialogs.edit(bug, testCaseChoices, testCaseLabel(bug.testCaseId())).ifPresent(dto ->
                FxAsync.run(() -> BugApi.update(projectId, bug.id(), dto), saved -> {
                    replace(saved);
                    statusLabel.setText("Đã cập nhật lỗi " + saved.code());
                }));
    }

    @FXML
    private void onAssign() {
        Long projectId = requireProject();
        BugDto bug = table.getSelectionModel().getSelectedItem();
        if (projectId == null || bug == null) {
            return;
        }
        if (developers.isEmpty()) {
            Alerts.error("Dự án chưa có Developer nào. Hãy thêm Developer vào dự án (màn hình Dự án).");
            return;
        }
        BugDialogs.chooseDeveloper(bug.code(), developers, bug.assigneeId()).ifPresent(dev ->
                FxAsync.run(() -> BugApi.assign(projectId, bug.id(), dev.id()), saved -> {
                    replace(saved);
                    statusLabel.setText("Đã phân công " + saved.code() + " cho " + dev.fullName());
                }));
    }

    private void onTransition(BugDto bug, BugStatus target) {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        BugDialogs.comment(bug.code(), target).ifPresent(comment ->
                FxAsync.run(() -> BugApi.transition(projectId, bug.id(), target, comment), saved -> {
                    replace(saved);
                    statusLabel.setText(saved.code() + ": " + BugLabels.status(saved.status()));
                }));
    }

    @FXML
    private void onAttach() {
        Long projectId = requireProject();
        BugDto bug = table.getSelectionModel().getSelectedItem();
        if (projectId == null || bug == null) {
            return;
        }
        List<Path> files = EvidenceViewer.choose(table.getScene().getWindow());
        if (files.isEmpty()) {
            return;
        }
        List<String> errors = EvidenceViewer.validate(files);
        if (!errors.isEmpty()) {
            Alerts.error(String.join("\n", errors));
            return;
        }
        attachButton.setDisable(true);
        statusLabel.setText("Đang tải lên " + files.size() + " minh chứng...");
        FxAsync.run(() -> {
            // tai lan luot, dung o tep loi dau tien; tep da tai len van hien trong danh sach
            BugDto saved = null;
            int done = 0;
            for (Path f : files) {
                try {
                    saved = BugApi.attach(projectId, bug.id(), f);
                    done++;
                } catch (ApiException e) {
                    return new Attached(saved, done, "Không tải lên được '" + f.getFileName() + "': " + e.getMessage());
                }
            }
            return new Attached(saved, done, null);
        }, result -> {
            if (result.bug() != null) {
                update(result.bug());
                statusLabel.setText("Đã đính kèm " + result.uploaded() + " minh chứng vào " + result.bug().code());
            } else {
                statusLabel.setText("");
            }
            // mo lai nut theo loi dang chon (co the nguoi dung da chuyen sang loi khac khi dang tai)
            EvidenceViewer.lock(attachButton, attachButtonHolder,
                    BugActions.attachLockReason(table.getSelectionModel().getSelectedItem(), role()));
            if (result.error() != null) {
                Alerts.error(result.error());
            }
        });
    }

    @FXML
    private void onDeleteAttachment() {
        BugDto bug = table.getSelectionModel().getSelectedItem();
        AttachmentDto a = attachmentList.getSelectionModel().getSelectedItem();
        Long projectId = projectId();
        if (projectId == null || bug == null || a == null || !Alerts.confirm(EvidenceFiles.deleteConfirm(a))) {
            return;
        }
        deletingAttachment = true;
        lockDeleteAttachment(a);
        statusLabel.setText("Đang xóa " + EvidenceFiles.label(a) + "...");
        FxAsync.run(() -> {
            try {
                BugApi.deleteAttachment(a.id());
            } catch (ApiException e) {
                return new Deleted(false, null, e.getMessage());
            }
            try {
                return new Deleted(true, BugApi.get(projectId, bug.id()), null);
            } catch (ApiException e) {
                return new Deleted(true, null, "Đã xóa minh chứng nhưng không tải lại được lỗi: " + e.getMessage());
            }
        }, result -> {
            deletingAttachment = false;
            if (result.bug() != null) {
                update(result.bug());
            } else if (result.deleted()) {
                attachmentList.getItems().remove(a);   // tai lai that bai: van bo muc da xoa khoi danh sach
            }
            statusLabel.setText(result.deleted() ? "Đã xóa minh chứng " + EvidenceFiles.label(a) : "");
            lockDeleteAttachment(attachmentList.getSelectionModel().getSelectedItem());
            if (result.error() != null) {
                Alerts.error(result.error());
            }
        });
    }

    private record Deleted(boolean deleted, BugDto bug, String error) {
    }

    private void lockDeleteAttachment(AttachmentDto a) {
        Long me = Session.user() == null ? null : Session.user().id();
        EvidenceViewer.lock(deleteAttachmentButton, deleteAttachmentHolder, deletingAttachment
                ? "Đang xóa minh chứng..." : EvidenceFiles.deleteLockReason(a, me, role(), null));
    }

    // ------------------------------------------------------------------ Hien thi

    private void showSelected(BugDto bug) {
        Long me = Session.user() == null ? null : Session.user().id();
        editButton.setDisable(!BugActions.canEdit(bug, me, role()));
        assignButton.setDisable(!BugActions.canAssign(bug, role()));
        EvidenceViewer.lock(attachButton, attachButtonHolder, BugActions.attachLockReason(bug, role()));
        transitionButtons.getChildren().clear();
        preview.setImage(null);
        if (bug == null) {
            selectedLabel.setText("Chọn một lỗi để xem chi tiết");
            detailArea.clear();
            historyTable.getItems().clear();
            attachmentList.getItems().clear();
            return;
        }
        selectedLabel.setText(bug.code() + " - " + BugLabels.status(bug.status()));
        for (BugStatus target : BugActions.allowedTargets(bug, me, role())) {
            Button b = new Button(BugLabels.action(target));
            if (target != BugStatus.REOPENED) {
                b.getStyleClass().add("primary");
            }
            b.setOnAction(e -> onTransition(bug, target));
            transitionButtons.getChildren().add(b);
        }
        if (transitionButtons.getChildren().isEmpty() && bug.status() != BugStatus.CLOSED) {
            transitionButtons.getChildren().add(new Label(waitingFor(bug)));
        }
        detailArea.setText(describe(bug));
        attachmentList.getItems().setAll(EvidenceFiles.of(bug.attachments(), bug.attachmentIds()));
        loadHistory(bug);
    }

    private void loadHistory(BugDto bug) {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        FxAsync.run(() -> BugApi.history(projectId, bug.id()), history -> {
            BugDto current = table.getSelectionModel().getSelectedItem();
            if (current != null && Objects.equals(current.id(), bug.id())) {
                historyTable.getItems().setAll(history);
            }
        });
    }

    /** Anh: xem ngay o khung ben phai. Video: bam vao (hoac Enter) de tai ve tep tam va mo bang trinh phat. */
    private void showEvidence(AttachmentDto a) {
        preview.setImage(null);
        if (a == null) {
            return;
        }
        if (EvidenceViewer.isVideo(a)) {
            statusLabel.setText("Video " + EvidenceFiles.label(a) + " - bấm vào video (hoặc Enter) để mở");
            return;
        }
        statusLabel.setText("Đang tải ảnh " + EvidenceFiles.label(a) + "...");
        FxAsync.run(() -> BugApi.downloadAttachment(a.id()), bytes -> {
            if (Objects.equals(attachmentList.getSelectionModel().getSelectedItem(), a)) {
                preview.setImage(new Image(new ByteArrayInputStream(bytes)));
                statusLabel.setText("");
            }
        });
    }

    private String describe(BugDto b) {
        StringBuilder sb = new StringBuilder();
        sb.append(b.code()).append(" - ").append(b.title()).append('\n');
        sb.append("Trạng thái: ").append(BugLabels.status(b.status()))
                .append("   Mức độ: ").append(name(b.severity()))
                .append("   Ưu tiên: ").append(name(b.priority())).append('\n');
        sb.append("Người báo lỗi: ").append(userName(b.reporterId()))
                .append("   Người xử lý: ").append(b.assigneeId() == null ? "(chưa phân công)" : userName(b.assigneeId()))
                .append('\n');
        if (b.testCaseId() != null) {
            sb.append("Test Case: ").append(testCaseLabel(b.testCaseId()));
            if (b.testResultId() != null) {
                sb.append("   (kết quả thực thi #").append(b.testResultId()).append(')');
            }
            sb.append('\n');
        }
        if (b.description() != null) {
            sb.append("\nMô tả:\n").append(b.description()).append('\n');
        }
        if (b.stepsToReproduce() != null) {
            sb.append("\nBước tái hiện:\n").append(b.stepsToReproduce()).append('\n');
        }
        return sb.toString();
    }

    /** Goi y ai se thao tac tiep khi nguoi dung hien tai khong co nut nao. */
    private String waitingFor(BugDto bug) {
        return switch (bug.status()) {
            case NEW -> "Chờ phân công Developer";
            case ASSIGNED, IN_PROGRESS, REOPENED -> "Chờ Developer " + userName(bug.assigneeId()) + " xử lý";
            case FIXED, RETEST -> "Chờ Tester kiểm thử lại";
            case CLOSED -> "";
        };
    }

    private void applyFilter() {
        BugStatus status = statusFilter.getValue() == null ? null : statusFilter.getValue().value();
        Severity severity = severityFilter.getValue() == null ? null : severityFilter.getValue().value();
        Long assignee = mineOnly.isSelected() && Session.user() != null ? Session.user().id() : null;
        filtered.setPredicate(new BugFilter(status, severity, assignee, searchField.getText()));
    }

    /** Thay loi trong danh sach bang ban moi tu backend va giu lua chon. */
    private record Attached(BugDto bug, int uploaded, String error) {
    }

    /** Cap nhat 1 loi trong bang ma khong doi lua chon (vd. tai minh chung xong khi nguoi dung da chon loi khac). */
    private void update(BugDto saved) {
        BugDto selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Objects.equals(selected.id(), saved.id())) {
            replace(saved);
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            if (Objects.equals(items.get(i).id(), saved.id())) {
                items.set(i, saved);
                break;
            }
        }
        reselect(selected == null ? null : selected.id());
    }

    private void replace(BugDto saved) {
        for (int i = 0; i < items.size(); i++) {
            if (Objects.equals(items.get(i).id(), saved.id())) {
                items.set(i, saved);
                break;
            }
        }
        reselect(saved.id());
        showSelected(table.getSelectionModel().getSelectedItem());
    }

    private void reselect(Long id) {
        if (id == null) {
            return;
        }
        filtered.stream().filter(b -> id.equals(b.id())).findFirst()
                .ifPresent(b -> table.getSelectionModel().select(b));
    }

    private Long selectedId() {
        BugDto b = table.getSelectionModel().getSelectedItem();
        return b == null ? null : b.id();
    }

    private String userName(Long id) {
        return id == null ? "" : userNames.getOrDefault(id, "#" + id);
    }

    private String testCaseLabel(Long id) {
        return id == null ? "" : testCaseCodes.getOrDefault(id, "TC #" + id);
    }

    private static ReadOnlyStringWrapper text(String s) {
        return new ReadOnlyStringWrapper(s == null ? "" : s);
    }

    private static String name(Enum<?> e) {
        return Vi.label(e);
    }

    private static Role role() {
        return Session.user() == null ? null : Session.user().role();
    }

    private Long requireProject() {
        Long id = projectId();
        if (id == null) {
            Alerts.error("Hãy chọn dự án trước (màn hình Dự án)");
        }
        return id;
    }

    private static Long projectId() {
        ProjectDto p = Session.currentProject();
        return p == null ? null : p.id();
    }
}
