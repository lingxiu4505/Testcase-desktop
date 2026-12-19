package com.tcm.desktop.feature.testcase;

import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.api.ApiException;
import com.tcm.desktop.api.ProjectApi;
import com.tcm.desktop.api.RequirementApi;
import com.tcm.desktop.api.TestCaseApi;
import com.tcm.desktop.api.TestRunApi;
import com.tcm.desktop.feature.auth.MenuAccess;
import com.tcm.desktop.feature.requirement.ModuleLabels;
import com.tcm.desktop.feature.testrun.ExecutionHistoryDialog;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** TV3 - Quan ly Test Case, tim kiem/loc, phan cong, import/export Excel (SRS 3.5) */
public class TestCasesController {

    /** Gia tri dac biet cua bo loc nguoi phu trach: chi Test Case chua phan cong. */
    static final long UNASSIGNED = -1L;

    @FXML private Label titleLabel;
    @FXML private TextField keywordField;
    @FXML private ComboBox<Choice<Long>> moduleFilter;
    @FXML private ComboBox<Choice<Priority>> priorityFilter;
    @FXML private ComboBox<Choice<TestStatus>> statusFilter;
    @FXML private ComboBox<Choice<Long>> assigneeFilter;
    @FXML private Button addButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Button assignButton;
    @FXML private Button claimButton;
    @FXML private Button releaseButton;
    @FXML private Button historyButton;
    @FXML private Button importButton;
    @FXML private TableView<TestCaseDto> table;
    @FXML private TableColumn<TestCaseDto, String> codeCol;
    @FXML private TableColumn<TestCaseDto, String> nameCol;
    @FXML private TableColumn<TestCaseDto, String> requirementCol;
    @FXML private TableColumn<TestCaseDto, String> moduleCol;
    @FXML private TableColumn<TestCaseDto, String> priorityCol;
    @FXML private TableColumn<TestCaseDto, String> statusCol;
    @FXML private TableColumn<TestCaseDto, String> assigneeCol;
    @FXML private TableColumn<TestCaseDto, String> originCol;
    @FXML private TextArea detailArea;
    @FXML private Label statusLabel;
    @FXML private Label emptyLabel;

    /** Du lieu tra cuu: module, yeu cau, thanh vien du an. */
    private record Lookups(List<ModuleDto> modules, List<RequirementDto> requirements, List<UserDto> members) {
    }

    private Map<Long, String> moduleNames = Map.of();
    private Map<Long, RequirementDto> requirements = Map.of();
    private Map<Long, UserDto> members = Map.of();
    private List<Choice<Long>> moduleChoices = List.of(new Choice<>(null, "(Không gắn module)"));
    private List<Choice<Long>> requirementChoices = List.of(new Choice<>(null, "(Không gắn yêu cầu)"));
    private List<UserDto> memberList = List.of();
    private boolean updatingFilters;

    @FXML
    private void initialize() {
        codeCol.setCellValueFactory(c -> text(c.getValue().code()));
        nameCol.setCellValueFactory(c -> text(c.getValue().name()));
        requirementCol.setCellValueFactory(c -> text(c.getValue().requirementCode()));
        moduleCol.setCellValueFactory(c -> text(c.getValue().moduleId() == null ? ""
                : moduleNames.getOrDefault(c.getValue().moduleId(), "")));
        priorityCol.setCellValueFactory(c -> text(TestCaseTexts.priority(c.getValue().priority())));
        statusCol.setCellValueFactory(c -> text(TestCaseTexts.status(c.getValue().status())));
        assigneeCol.setCellValueFactory(c -> text(userName(c.getValue().assigneeId())));
        originCol.setCellValueFactory(c -> text(TestCaseTexts.origin(c.getValue().origin())));

        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.getSelectionModel().getSelectedItems().addListener((ListChangeListener<TestCaseDto>) ch -> onSelectionChanged());
        table.setRowFactory(tv -> {
            TableRow<TestCaseDto> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && editButton.isVisible() && !editButton.isDisabled()) {
                    onEdit();
                }
            });
            return row;
        });

        Role role = Session.user() == null ? null : Session.user().role();
        boolean canEdit = MenuAccess.canEditTestCases(role);   // Tester/PM; Admin, Developer chi xem
        show(addButton, canEdit);
        show(editButton, canEdit);
        show(deleteButton, canEdit);
        show(importButton, canEdit);
        show(assignButton, MenuAccess.canAssignTestCases(role));
        show(claimButton, MenuAccess.canClaimTestCases(role));
        show(releaseButton, MenuAccess.canClaimTestCases(role));
        onSelectionChanged();

        priorityFilter.getItems().setAll(Choice.list("(Mọi mức ưu tiên)", Arrays.asList(Priority.values()),
                TestCaseTexts::priority));
        statusFilter.getItems().setAll(Choice.list("(Mọi trạng thái)", Arrays.asList(TestStatus.values()),
                TestCaseTexts::status));
        moduleFilter.getItems().setAll(new Choice<>(null, "(Tất cả module)"));
        assigneeFilter.getItems().setAll(assigneeFilterChoices(List.of()));
        selectFirst(priorityFilter, statusFilter, moduleFilter, assigneeFilter);
        for (ComboBox<?> combo : List.of(moduleFilter, priorityFilter, statusFilter, assigneeFilter)) {
            combo.valueProperty().addListener((obs, o, n) -> {
                if (!updatingFilters) {
                    refresh();
                }
            });
        }

        ProjectDto project = Session.currentProject();
        if (project == null) {
            titleLabel.setText("Test Case - hãy chọn dự án ở màn hình Dự án");
            statusLabel.setText("Chưa chọn dự án");
            return;
        }
        titleLabel.setText("Test Case - " + project.name());
        reloadAll();
    }

    /** Tai lai du lieu tra cuu (module, yeu cau, thanh vien) roi danh sach. */
    @FXML
    private void reloadAll() {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        FxAsync.run(() -> new Lookups(ProjectApi.modules(projectId), RequirementApi.list(projectId, null),
                ProjectApi.members(projectId)), this::applyLookups);
        refresh();
    }

    @FXML
    private void refresh() {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        TestCaseApi.Filter filter = currentFilter();
        statusLabel.setText("Đang tải...");
        FxAsync.run(() -> TestCaseApi.list(projectId, filter), list -> {
            Set<Long> selected = selectedIds();
            table.getItems().setAll(list);
            reselect(selected);
            boolean filtered = !filter.equals(TestCaseApi.Filter.none());
            statusLabel.setText(list.size() + " Test Case" + (filtered ? " (đang lọc)" : ""));
            emptyLabel.setText(emptyMessage(filtered));
        });
    }

    /** Bang rong: dang loc thi nhac bo loc (de khong tuong du an trong), khong loc thi goi y cach tao Test Case. */
    static String emptyMessage(boolean filtered) {
        return filtered
                ? "Không có Test Case nào khớp bộ lọc. Bấm \"Xóa lọc\" để xem tất cả."
                : "Không có Test Case nào. Bấm \"Thêm\", \"Import Excel...\" hoặc sinh bằng AI.";
    }

    @FXML
    private void clearFilters() {
        updatingFilters = true;
        try {
            keywordField.clear();
            selectFirst(priorityFilter, statusFilter, moduleFilter, assigneeFilter);
        } finally {
            updatingFilters = false;
        }
        refresh();
    }

    // ------------------------------------------------------------------ Them / sua / xoa

    @FXML
    private void onAdd() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        Choice<Long> module = moduleFilter.getValue();
        TestCaseDialogs.edit(null, moduleChoices, requirementChoices, module == null ? null : module.value())
                .ifPresent(dto -> FxAsync.run(() -> TestCaseApi.create(projectId, dto), saved -> {
                    refresh();
                    statusLabel.setText("Đã thêm Test Case " + saved.code());
                }));
    }

    @FXML
    private void onEdit() {
        Long projectId = requireProject();
        TestCaseDto selected = table.getSelectionModel().getSelectedItem();
        if (projectId == null || selected == null) {
            return;
        }
        TestCaseDialogs.edit(selected, moduleChoices, requirementChoices, null)
                .ifPresent(dto -> FxAsync.run(() -> TestCaseApi.update(projectId, selected.id(), dto), saved -> {
                    refresh();
                    statusLabel.setText("Đã cập nhật Test Case " + saved.code());
                }));
    }

    @FXML
    private void onDelete() {
        Long projectId = requireProject();
        List<TestCaseDto> selected = List.copyOf(table.getSelectionModel().getSelectedItems());
        if (projectId == null || selected.isEmpty()) {
            return;
        }
        String what = selected.size() == 1 ? "Test Case " + TestCaseTexts.title(selected.get(0))
                : selected.size() + " Test Case đã chọn";
        if (!Alerts.confirm("Xóa " + what + "?\nKết quả thực thi của Test Case cũng bị xóa; Bug liên quan được giữ lại.")) {
            return;
        }
        FxAsync.run(() -> {
            selected.forEach(tc -> TestCaseApi.delete(projectId, tc.id()));
            return selected.size();
        }, n -> {
            refresh();
            statusLabel.setText("Đã xóa " + n + " Test Case");
        });
    }

    // ------------------------------------------------------------------ Phan cong / lich su

    /** Tester tu nhan cac Test Case dang chon (chua ai phu trach). */
    @FXML
    private void onClaim() {
        Long projectId = requireProject();
        List<Long> ids = table.getSelectionModel().getSelectedItems().stream().map(TestCaseDto::id).toList();
        if (projectId == null || ids.isEmpty()) {
            return;
        }
        FxAsync.run(() -> TestCaseApi.claim(projectId, ids), saved -> {
            refresh();
            statusLabel.setText("Đã nhận " + saved.size() + " Test Case");
        });
    }

    /** Tester tra lai cac Test Case minh dang phu trach. */
    @FXML
    private void onRelease() {
        Long projectId = requireProject();
        List<Long> ids = table.getSelectionModel().getSelectedItems().stream().map(TestCaseDto::id).toList();
        if (projectId == null || ids.isEmpty()
                || !Alerts.confirm("Trả lại " + ids.size() + " Test Case? Test Case sẽ không còn người phụ trách.")) {
            return;
        }
        FxAsync.run(() -> TestCaseApi.release(projectId, ids), saved -> {
            refresh();
            statusLabel.setText("Đã trả lại " + saved.size() + " Test Case");
        });
    }

    /** Nhan duoc khi moi dong dang chon chua ai phu trach hoac da la cua minh, va co it nhat 1 dong chua ai nhan. */
    static boolean canClaim(List<TestCaseDto> selected, Long me) {
        return me != null && !selected.isEmpty()
                && selected.stream().allMatch(tc -> tc.assigneeId() == null || tc.assigneeId().equals(me))
                && selected.stream().anyMatch(tc -> tc.assigneeId() == null);
    }

    /** Tra lai duoc khi moi dong dang chon deu la cua minh. */
    static boolean canRelease(List<TestCaseDto> selected, Long me) {
        return me != null && !selected.isEmpty() && selected.stream().allMatch(tc -> me.equals(tc.assigneeId()));
    }

    private static Long myId() {
        return Session.user() == null ? null : Session.user().id();
    }

    @FXML
    private void onAssign() {
        Long projectId = requireProject();
        List<TestCaseDto> selected = List.copyOf(table.getSelectionModel().getSelectedItems());
        if (projectId == null || selected.isEmpty()) {
            return;
        }
        Long current = selected.stream().map(TestCaseDto::assigneeId).distinct().count() == 1
                ? selected.get(0).assigneeId() : null;
        TestCaseDialogs.assign(selected.size(), memberList, current).ifPresent(choice -> {
            List<Long> ids = selected.stream().map(TestCaseDto::id).toList();
            FxAsync.run(() -> TestCaseApi.assign(projectId, ids, choice.value()), saved -> {
                refresh();
                statusLabel.setText(choice.value() == null ? "Đã bỏ phân công " + saved.size() + " Test Case"
                        : "Đã phân công " + saved.size() + " Test Case cho " + userName(choice.value()));
            });
        });
    }

    @FXML
    private void onHistory() {
        Long projectId = requireProject();
        TestCaseDto selected = table.getSelectionModel().getSelectedItem();
        if (projectId == null || selected == null) {
            return;
        }
        record History(List<TestResultDto> results, List<TestRunDto> runs) {
        }
        FxAsync.run(() -> new History(TestCaseApi.history(projectId, selected.id()), TestRunApi.list(projectId)),
                h -> ExecutionHistoryDialog.show(selected, h.results(),
                        h.runs().stream().collect(Collectors.toMap(TestRunDto::id, TestRunDto::name)),
                        userNames()));
    }

    // ------------------------------------------------------------------ Excel

    @FXML
    private void onImport() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn file Excel Test Case");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx, *.xls)", "*.xlsx", "*.xls"));
        File file = chooser.showOpenDialog(table.getScene().getWindow());
        if (file == null) {
            return;
        }
        statusLabel.setText("Đang import " + file.getName() + "...");
        FxAsync.run(() -> TestCaseApi.importExcel(projectId, file.toPath()), saved -> {
            refresh();
            Alerts.info("Đã import " + saved.size() + " Test Case từ " + file.getName());
        });
    }

    @FXML
    private void onExport() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu file Excel Test Case");
        chooser.setInitialFileName("testcases-" + Session.currentProject().code() + ".xlsx");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));
        File file = chooser.showSaveDialog(table.getScene().getWindow());
        if (file == null) {
            return;
        }
        TestCaseApi.Filter filter = currentFilter();
        FxAsync.run(() -> {
            byte[] bytes = TestCaseApi.exportExcel(projectId, filter);
            try {
                Files.write(file.toPath(), bytes);
            } catch (IOException e) {
                throw new ApiException(0, "FILE_WRITE_ERROR", "Không ghi được tệp " + file.getName()
                        + " (tệp đang mở trong Excel?)");
            }
            return file;
        }, saved -> Alerts.info("Đã xuất Test Case ra " + saved.getAbsolutePath()));
    }

    // ------------------------------------------------------------------ noi bo

    private void applyLookups(Lookups l) {
        moduleNames = ModuleLabels.of(l.modules());
        requirements = l.requirements().stream().collect(Collectors.toMap(RequirementDto::id, Function.identity()));
        members = new HashMap<>();
        l.members().forEach(u -> members.put(u.id(), u));
        memberList = l.members();
        moduleChoices = Choice.list("(Không gắn module)", moduleNames.keySet(), moduleNames::get);
        requirementChoices = Choice.list("(Không gắn yêu cầu)", l.requirements().stream().map(RequirementDto::id).toList(),
                id -> requirements.get(id).code() + " - " + requirements.get(id).title());

        updatingFilters = true;
        try {
            Long module = value(moduleFilter);
            List<Choice<Long>> moduleOptions = Choice.list("(Tất cả module)", moduleNames.keySet(), moduleNames::get);
            moduleFilter.getItems().setAll(moduleOptions);
            moduleFilter.setValue(Choice.find(moduleOptions, module));
            Long assignee = value(assigneeFilter);
            List<Choice<Long>> assigneeOptions = assigneeFilterChoices(l.members());
            assigneeFilter.getItems().setAll(assigneeOptions);
            assigneeFilter.setValue(Choice.find(assigneeOptions, assignee));
        } finally {
            updatingFilters = false;
        }
        table.refresh();
        onSelectionChanged();
    }

    /** "(Moi nguoi)", "(Chua phan cong)", roi tung thanh vien. */
    static List<Choice<Long>> assigneeFilterChoices(List<UserDto> members) {
        List<Choice<Long>> choices = new java.util.ArrayList<>(
                Choice.list("(Mọi người phụ trách)", List.of(UNASSIGNED), id -> "(Chưa phân công)"));
        members.forEach(u -> choices.add(new Choice<>(u.id(), u.fullName())));
        return choices;
    }

    /** Bo loc gui len backend tu cac o loc tren man hinh. */
    static TestCaseApi.Filter filter(String keyword, Long moduleId, Priority priority, TestStatus status, Long assignee) {
        boolean unassigned = assignee != null && assignee == UNASSIGNED;
        return new TestCaseApi.Filter(keyword == null || keyword.isBlank() ? null : keyword.strip(), moduleId, null,
                priority, status, unassigned ? null : assignee, unassigned);
    }

    private TestCaseApi.Filter currentFilter() {
        return filter(keywordField.getText(), value(moduleFilter), value(priorityFilter), value(statusFilter),
                value(assigneeFilter));
    }

    private void onSelectionChanged() {
        int count = table.getSelectionModel().getSelectedItems().size();
        TestCaseDto one = count == 1 ? table.getSelectionModel().getSelectedItem() : null;
        editButton.setDisable(one == null);
        historyButton.setDisable(one == null);
        deleteButton.setDisable(count == 0);
        assignButton.setDisable(count == 0);
        List<TestCaseDto> sel = List.copyOf(table.getSelectionModel().getSelectedItems());
        claimButton.setDisable(!canClaim(sel, myId()));
        releaseButton.setDisable(!canRelease(sel, myId()));
        if (one == null) {
            detailArea.setText(count > 1 ? "Đang chọn " + count + " Test Case" : "");
            return;
        }
        RequirementDto req = one.requirementId() == null ? null : requirements.get(one.requirementId());
        String reqLabel = req == null ? one.requirementCode() : req.code() + " - " + req.title();
        detailArea.setText(TestCaseTexts.details(one, one.moduleId() == null ? null : moduleNames.get(one.moduleId()),
                reqLabel, userName(one.assigneeId())));
    }

    private Map<Long, String> userNames() {
        Map<Long, String> names = new HashMap<>();
        members.forEach((id, u) -> names.put(id, u.fullName()));
        return names;
    }

    private String userName(Long id) {
        if (id == null) {
            return "Chưa phân công";
        }
        UserDto u = members.get(id);
        return u == null ? "#" + id : u.fullName();
    }

    private Set<Long> selectedIds() {
        return table.getSelectionModel().getSelectedItems().stream().map(TestCaseDto::id).collect(Collectors.toSet());
    }

    private void reselect(Set<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        for (int i = 0; i < table.getItems().size(); i++) {
            if (ids.contains(table.getItems().get(i).id())) {
                table.getSelectionModel().select(i);
            }
        }
    }

    @SafeVarargs
    private static void selectFirst(ComboBox<? extends Choice<?>>... combos) {
        for (ComboBox<? extends Choice<?>> c : combos) {
            c.getSelectionModel().selectFirst();
        }
    }

    private static <T> T value(ComboBox<Choice<T>> combo) {
        return combo.getValue() == null ? null : combo.getValue().value();
    }

    private static ReadOnlyStringWrapper text(String s) {
        return new ReadOnlyStringWrapper(s == null ? "" : s);
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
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
