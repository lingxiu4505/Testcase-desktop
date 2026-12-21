package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.desktop.api.ApiException;
import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.api.ProjectApi;
import com.tcm.desktop.api.TestCaseApi;
import com.tcm.desktop.api.TestRunApi;
import com.tcm.desktop.feature.auth.MenuAccess;
import com.tcm.desktop.feature.testcase.Choice;
import com.tcm.desktop.feature.testcase.TestCaseTexts;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

import java.util.Arrays;
import java.util.HashMap;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** TV3 - Tao Test Run, nhap ket qua, dinh kem anh, tao Bug tu ket qua Fail (SRS 3.6) */
public class TestRunsController {

    @FXML private Label titleLabel;
    @FXML private Button createButton;
    @FXML private Button startButton;
    @FXML private Button completeButton;
    @FXML private Button deleteRunButton;
    @FXML private TableView<TestRunDto> runTable;
    @FXML private TableColumn<TestRunDto, String> runNameCol;
    @FXML private TableColumn<TestRunDto, String> runStatusCol;
    @FXML private TableColumn<TestRunDto, String> runDatesCol;
    @FXML private TableColumn<TestRunDto, String> runCountCol;
    @FXML private Label runTitleLabel;
    @FXML private ProgressBar progressBar;
    @FXML private Label progressLabel;
    @FXML private ComboBox<Choice<TestStatus>> resultFilter;
    @FXML private Button executeButton;
    @FXML private Button evidenceButton;
    @FXML private Button bugButton;
    @FXML private Button historyButton;
    @FXML private TableView<TestResultDto> resultTable;
    @FXML private TableColumn<TestResultDto, String> caseCodeCol;
    @FXML private TableColumn<TestResultDto, String> caseNameCol;
    @FXML private TableColumn<TestResultDto, String> casePriorityCol;
    @FXML private TableColumn<TestResultDto, String> resultStatusCol;
    @FXML private TableColumn<TestResultDto, String> actualCol;
    @FXML private TableColumn<TestResultDto, String> testerCol;
    @FXML private TableColumn<TestResultDto, String> executedCol;
    @FXML private TableColumn<TestResultDto, String> imagesCol;
    @FXML private TextArea detailArea;
    @FXML private Label statusLabel;

    private final ObservableList<TestResultDto> results = FXCollections.observableArrayList();
    private final FilteredList<TestResultDto> shownResults = new FilteredList<>(results);
    private Map<Long, TestCaseDto> cases = Map.of();
    private Map<Long, String> userNames = Map.of();
    private boolean canRun;
    private boolean canManage;

    private record Lookups(List<TestCaseDto> cases, List<UserDto> members) {
    }

    @FXML
    private void initialize() {
        runNameCol.setCellValueFactory(c -> text(c.getValue().name()));
        runStatusCol.setCellValueFactory(c -> text(TestRunTexts.runStatus(c.getValue().status())));
        runDatesCol.setCellValueFactory(c -> text(dates(c.getValue())));
        runCountCol.setCellValueFactory(c -> text(String.valueOf(
                c.getValue().testCaseIds() == null ? 0 : c.getValue().testCaseIds().size())));
        runTable.getSelectionModel().selectedItemProperty().addListener((obs, o, run) -> onRunSelected(run));

        caseCodeCol.setCellValueFactory(c -> text(caseOf(c.getValue()).map(TestCaseDto::code).orElse("#" + c.getValue().testCaseId())));
        caseNameCol.setCellValueFactory(c -> text(caseOf(c.getValue()).map(TestCaseDto::name).orElse("")));
        casePriorityCol.setCellValueFactory(c -> text(caseOf(c.getValue())
                .map(tc -> TestCaseTexts.priority(tc.priority())).orElse("")));
        resultStatusCol.setCellValueFactory(c -> text(TestCaseTexts.status(c.getValue().status())));
        resultStatusCol.setCellFactory(col -> new StatusCell());
        actualCol.setCellValueFactory(c -> text(ExecutionHistoryDialog.oneLine(c.getValue().actualResult())));
        testerCol.setCellValueFactory(c -> text(c.getValue().testerId() == null ? ""
                : userNames.getOrDefault(c.getValue().testerId(), "#" + c.getValue().testerId())));
        executedCol.setCellValueFactory(c -> text(TestRunTexts.time(c.getValue().executedAt())));
        imagesCol.setCellValueFactory(c -> text(c.getValue().attachmentIds() == null || c.getValue().attachmentIds().isEmpty()
                ? "" : String.valueOf(c.getValue().attachmentIds().size())));
        resultTable.setItems(shownResults);
        resultTable.getSelectionModel().selectedItemProperty().addListener((obs, o, r) -> onResultSelected(r));
        resultTable.setRowFactory(tv -> {
            TableRow<TestResultDto> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && !executeButton.isDisabled()) {
                    onExecute();
                }
            });
            return row;
        });

        resultFilter.getItems().setAll(Choice.list("(Mọi trạng thái)", Arrays.asList(TestStatus.values()),
                TestCaseTexts::status));
        resultFilter.getSelectionModel().selectFirst();
        resultFilter.valueProperty().addListener((obs, o, n) -> shownResults.setPredicate(
                n == null || n.value() == null ? null : r -> r.status() == n.value()));

        Role role = Session.user() == null ? null : Session.user().role();
        canRun = MenuAccess.canRunTests(role);
        canManage = MenuAccess.canDeleteTestRuns(role);
        show(createButton, canRun);
        show(startButton, canRun);
        show(completeButton, canRun);
        show(executeButton, canRun);
        show(bugButton, canRun);
        show(deleteRunButton, canManage);
        onRunSelected(null);

        ProjectDto project = Session.currentProject();
        if (project == null) {
            titleLabel.setText("Thực thi kiểm thử - hãy chọn dự án ở màn hình Dự án");
            statusLabel.setText("Chưa chọn dự án");
            return;
        }
        titleLabel.setText("Thực thi kiểm thử - " + project.name());
        reloadAll();
    }

    /** Tai Test Case + thanh vien (de hien ten), roi danh sach dot. */
    @FXML
    private void reloadAll() {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        FxAsync.run(() -> new Lookups(TestCaseApi.list(projectId, TestCaseApi.Filter.none()), ProjectApi.members(projectId)),
                l -> {
                    cases = l.cases().stream().collect(Collectors.toMap(TestCaseDto::id, Function.identity()));
                    Map<Long, String> names = new HashMap<>();
                    l.members().forEach(u -> names.put(u.id(), u.fullName()));
                    userNames = names;
                    resultTable.refresh();
                    loadRuns(selectedRunId());
                });
    }

    private void loadRuns(Long selectId) {
        Long projectId = projectId();
        statusLabel.setText("Đang tải...");
        FxAsync.run(() -> TestRunApi.list(projectId), runs -> {
            runTable.getItems().setAll(runs);
            statusLabel.setText(runs.size() + " đợt kiểm thử");
            runs.stream().filter(r -> r.id().equals(selectId)).findFirst()
                    .ifPresentOrElse(r -> runTable.getSelectionModel().select(r), () -> onRunSelected(null));
        });
    }

    // ------------------------------------------------------------------ Dot kiem thu

    @FXML
    private void onCreate() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        List<TestCaseDto> all = cases.values().stream()
                .sorted((a, b) -> a.code().compareToIgnoreCase(b.code())).toList();
        if (all.isEmpty()) {
            Alerts.error("Dự án chưa có Test Case nào - hãy tạo Test Case trước");
            return;
        }
        TestRunDialogs.createRun(all).ifPresent(dto -> FxAsync.run(() -> TestRunApi.create(projectId, dto), saved -> {
            loadRuns(saved.id());
            statusLabel.setText("Đã tạo đợt " + saved.name() + " với " + saved.testCaseIds().size() + " Test Case");
        }));
    }

    @FXML
    private void onStart() {
        changeStatus(TestRunStatus.IN_PROGRESS);
    }

    @FXML
    private void onComplete() {
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        if (run == null) {
            return;
        }
        RunProgress p = RunProgress.of(results);
        String warn = p.count(TestStatus.NOT_RUN) > 0 ? "\nCòn " + p.count(TestStatus.NOT_RUN) + " Test Case chưa chạy." : "";
        if (Alerts.confirm("Hoàn thành đợt \"" + run.name() + "\"? Sau đó không nhập kết quả được nữa." + warn)) {
            changeStatus(TestRunStatus.COMPLETED);
        }
    }

    private void changeStatus(TestRunStatus target) {
        Long projectId = requireProject();
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        if (projectId == null || run == null) {
            return;
        }
        FxAsync.run(() -> TestRunApi.changeStatus(projectId, run.id(), target), saved -> {
            loadRuns(saved.id());
            statusLabel.setText("Đợt " + saved.name() + ": " + TestRunTexts.runStatus(saved.status()));
        });
    }

    @FXML
    private void onDeleteRun() {
        Long projectId = requireProject();
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        if (projectId == null || run == null) {
            return;
        }
        if (!Alerts.confirm("Xóa đợt kiểm thử \"" + run.name() + "\" và toàn bộ kết quả của đợt?")) {
            return;
        }
        FxAsync.run(() -> {
            TestRunApi.delete(projectId, run.id());
            return run;
        }, deleted -> {
            loadRuns(null);
            statusLabel.setText("Đã xóa đợt " + deleted.name());
        });
    }

    // ------------------------------------------------------------------ Ket qua

    @FXML
    private void onExecute() {
        Long projectId = requireProject();
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        TestResultDto result = resultTable.getSelectionModel().getSelectedItem();
        if (projectId == null || run == null || result == null) {
            return;
        }
        TestCaseDto tc = caseOf(result).orElse(null);
        if (tc == null) {
            Alerts.error("Không tìm thấy Test Case #" + result.testCaseId() + " - bấm Làm mới");
            return;
        }
        TestRunDialogs.execute(tc, result).ifPresent(input -> {
            statusLabel.setText(input.evidence().isEmpty() ? "Đang lưu kết quả..."
                    : "Đang lưu kết quả và tải lên " + input.evidence().size() + " minh chứng...");
            execute(projectId, run, tc, result, input);
        });
    }

    private void execute(long projectId, TestRunDto run, TestCaseDto tc, TestResultDto result, ExecutionInput input) {
        FxAsync.run(() -> {
            TestResultDto saved = TestRunApi.record(projectId, result.id(), input.status(), input.actualResult(), input.note());
            // ket qua da luu: loi tai len (vd. video qua lon, mat mang) khong duoc lam mat ket qua tren bang
            int uploaded = 0;
            String uploadError = null;
            for (Path p : input.evidence()) {
                try {
                    TestRunApi.uploadEvidence(saved.id(), p);
                    uploaded++;
                } catch (ApiException e) {
                    uploadError = "Đã lưu kết quả nhưng không tải lên được '" + p.getFileName() + "': " + e.getMessage();
                    break;
                }
            }
            return new Executed(saved, uploaded, uploadError);
        }, done -> {
            TestResultDto saved = done.saved();
            statusLabel.setText(tc.code() + ": " + TestCaseTexts.status(saved.status())
                    + (done.uploaded() == 0 ? "" : " (" + done.uploaded() + " minh chứng)"));
            loadResults(run, saved.id());
            loadRuns(run.id());
            if (done.uploadError() != null) {
                Alerts.error(done.uploadError());
            }
            if (saved.status() == TestStatus.FAIL && Alerts.confirm("Test Case bị Fail. Tạo Bug ngay?")) {
                openBugForm(projectId, run, tc, saved, done.uploaded());
            }
        });
    }

    private record Executed(TestResultDto saved, int uploaded, String uploadError) {
    }

    @FXML
    private void onEvidence() {
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        TestResultDto result = resultTable.getSelectionModel().getSelectedItem();
        if (run == null || result == null) {
            return;
        }
        String lockReason = EvidenceFiles.testRunLockReason(Session.user() == null ? null : Session.user().role(), canRun,
                run.status(), result.executedAt() != null);
        EvidenceDialog.show(EvidenceFiles.of(result.attachments(), result.attachmentIds()),
                lockReason == null ? result.id() : null, lockReason, EvidenceFiles.testRunDeleteLock(run.status()),
                () -> loadResults(run, result.id()));
    }

    @FXML
    private void onCreateBug() {
        Long projectId = requireProject();
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        TestResultDto result = resultTable.getSelectionModel().getSelectedItem();
        if (projectId == null || run == null || result == null || result.status() != TestStatus.FAIL) {
            return;
        }
        caseOf(result).ifPresent(tc -> openBugForm(projectId, run, tc, result, 0));
    }

    private void openBugForm(long projectId, TestRunDto run, TestCaseDto tc, TestResultDto result, int newImages) {
        int images = (result.attachmentIds() == null ? 0 : result.attachmentIds().size()) + newImages;
        BugDto draft = BugDraft.from(projectId, tc, result, run.name(), images);
        TestRunDialogs.bug(draft, TestCaseTexts.title(tc)).ifPresent(bug ->
                FxAsync.run(() -> TestRunApi.createBug(projectId, bug),
                        saved -> Alerts.info("Đã tạo Bug " + (saved == null || saved.code() == null ? "" : saved.code())
                                + " cho " + tc.code() + ". Theo dõi tại màn hình Bug.")));
    }

    @FXML
    private void onHistory() {
        Long projectId = requireProject();
        TestResultDto result = resultTable.getSelectionModel().getSelectedItem();
        if (projectId == null || result == null) {
            return;
        }
        TestCaseDto tc = caseOf(result).orElse(null);
        if (tc == null) {
            return;
        }
        Map<Long, String> runNames = runTable.getItems().stream()
                .collect(Collectors.toMap(TestRunDto::id, TestRunDto::name));
        FxAsync.run(() -> TestCaseApi.history(projectId, tc.id()),
                history -> ExecutionHistoryDialog.show(tc, history, runNames, userNames));
    }

    // ------------------------------------------------------------------ noi bo

    private void onRunSelected(TestRunDto run) {
        boolean has = run != null;
        startButton.setDisable(!has || run.status() != TestRunStatus.PLANNED);
        completeButton.setDisable(!has || run.status() != TestRunStatus.IN_PROGRESS);
        deleteRunButton.setDisable(!has);
        if (!has) {
            results.clear();
            runTitleLabel.setText("Chọn một đợt kiểm thử");
            updateProgress();
            onResultSelected(null);
            return;
        }
        runTitleLabel.setText(run.name() + " - " + TestRunTexts.runStatus(run.status())
                + (run.description() == null ? "" : " - " + run.description()));
        loadResults(run, selectedResultCaseId());
    }

    private void loadResults(TestRunDto run, Long selectId) {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        Long previousCase = selectedResultCaseId();
        FxAsync.run(() -> TestRunApi.results(projectId, run.id()), list -> {
            results.setAll(list);
            updateProgress();
            // giu dong dang chon: theo id ket qua moi, hoac theo Test Case
            shownResults.stream()
                    .filter(r -> r.id().equals(selectId) || r.testCaseId().equals(previousCase))
                    .findFirst()
                    .ifPresent(r -> resultTable.getSelectionModel().select(r));
            onResultSelected(resultTable.getSelectionModel().getSelectedItem());
        });
    }

    private void onResultSelected(TestResultDto r) {
        TestRunDto run = runTable.getSelectionModel().getSelectedItem();
        boolean has = r != null;
        executeButton.setDisable(!has || run == null || run.status() == TestRunStatus.COMPLETED);
        evidenceButton.setDisable(!has);
        bugButton.setDisable(!has || r.status() != TestStatus.FAIL);
        historyButton.setDisable(!has);
        if (!has) {
            detailArea.clear();
            return;
        }
        TestCaseDto tc = caseOf(r).orElse(null);
        StringBuilder sb = new StringBuilder(TestCaseTexts.details(tc, null, null, null));
        sb.append("\n\n--- Lần thực thi này ---\nTrạng thái: ").append(TestCaseTexts.status(r.status()));
        if (r.executedAt() != null) {
            sb.append("\nThời gian: ").append(TestRunTexts.time(r.executedAt()));
        }
        if (r.actualResult() != null) {
            sb.append("\nKết quả thực tế:\n").append(r.actualResult());
        }
        if (r.note() != null) {
            sb.append("\nGhi chú:\n").append(r.note());
        }
        detailArea.setText(sb.toString());
    }

    private void updateProgress() {
        RunProgress p = RunProgress.of(results);
        progressBar.setProgress(p.ratio());
        progressLabel.setText(results.isEmpty() ? "" : p.summary() + " - Tỉ lệ Pass " + p.passRate() + "%");
    }

    private java.util.Optional<TestCaseDto> caseOf(TestResultDto r) {
        return java.util.Optional.ofNullable(r == null ? null : cases.get(r.testCaseId()));
    }

    private Long selectedRunId() {
        TestRunDto r = runTable.getSelectionModel().getSelectedItem();
        return r == null ? null : r.id();
    }

    private Long selectedResultCaseId() {
        TestResultDto r = resultTable.getSelectionModel().getSelectedItem();
        return r == null ? null : r.testCaseId();
    }

    private static String dates(TestRunDto run) {
        if (run.startDate() == null && run.endDate() == null) {
            return "";
        }
        return TestRunTexts.date(run.startDate()) + " - " + TestRunTexts.date(run.endDate());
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

    /** To mau trang thai: Pass xanh, Fail do, Blocked cam (mau o app.css: .status-pass/fail/blocked). */
    private static final class StatusCell extends TableCell<TestResultDto, String> {
        private static final List<String> STATUS_CLASSES = List.of("status-pass", "status-fail", "status-blocked");

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty ? null : item);
            String styleClass = empty || item == null ? null : switch (item) {
                case "Pass" -> "status-pass";
                case "Fail" -> "status-fail";
                case "Blocked" -> "status-blocked";
                default -> null;
            };
            getStyleClass().removeAll(STATUS_CLASSES);
            if (styleClass != null) {
                getStyleClass().add(styleClass);
            }
        }
    }
}
