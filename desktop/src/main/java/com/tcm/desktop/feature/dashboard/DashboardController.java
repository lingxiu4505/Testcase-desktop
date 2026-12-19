package com.tcm.desktop.feature.dashboard;

import com.tcm.common.dto.DashboardDto;
import com.tcm.common.dto.DashboardDto.MemberProgress;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.util.Vi;
import com.tcm.desktop.api.ApiException;
import com.tcm.desktop.api.DashboardApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** TV4 - Dashboard (SRS 3.8). */
public class DashboardController {

    @FXML private Label titleLabel;
    @FXML private Label totalLabel;
    @FXML private Label progressLabel;
    @FXML private Label passRateLabel;
    @FXML private Label bugLabel;
    @FXML private Label coverageLabel;
    /* Ten bien mau khai bao o .root trong app.css (khong viet cung ma mau o day). */
    private static final Map<TestStatus, String> STATUS_COLORS = Map.of(
            TestStatus.PASS, "-c-success", TestStatus.FAIL, "-c-danger",
            TestStatus.BLOCKED, "-c-warning", TestStatus.NOT_RUN, "-c-pending");
    private static final Map<Severity, String> SEVERITY_COLORS = Map.of(
            Severity.TRIVIAL, "-c-pending", Severity.MINOR, "-c-sev-minor", Severity.MAJOR, "-c-warning",
            Severity.CRITICAL, "-c-sev-critical", Severity.BLOCKER, "-c-danger");

    /** To mau cho lat banh / cot (node duoc chart tao ngay khi them du lieu vao chart). */
    private static void paint(javafx.scene.Node node, String color, String property) {
        if (node != null) {
            node.setStyle(property + ": " + color + ";");
        }
    }

    @FXML private PieChart statusChart;
    @FXML private BarChart<String, Number> severityChart;
    @FXML private NumberAxis severityAxis;
    @FXML private TableView<MemberProgress> memberTable;
    @FXML private TableColumn<MemberProgress, String> memberNameCol;
    @FXML private TableColumn<MemberProgress, Long> memberAssignedCol;
    @FXML private TableColumn<MemberProgress, Long> memberExecutedCol;
    @FXML private TableColumn<MemberProgress, String> memberPercentCol;
    @FXML private Button exportButton;
    @FXML private Label statusLabel;

    @FXML
    private void initialize() {
        memberNameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().fullName()));
        memberAssignedCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().assigned()));
        memberExecutedCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().executed()));
        memberPercentCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                DashboardStats.formatPercent(DashboardStats.memberPercent(c.getValue()))));
        // so loi la so nguyen: buoc chia 1, khong hien so le
        severityAxis.setTickUnit(1);
        severityAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(severityAxis) {
            @Override
            public String toString(Number n) {
                return n.doubleValue() == Math.rint(n.doubleValue()) ? String.valueOf(n.longValue()) : "";
            }
        });

        ProjectDto project = Session.currentProject();
        if (project == null) {
            titleLabel.setText("Dashboard - hãy chọn dự án ở màn hình Dự án");
            exportButton.setDisable(true);
            return;
        }
        titleLabel.setText("Dashboard - " + project.name());
        refresh();
    }

    @FXML
    private void refresh() {
        ProjectDto project = Session.currentProject();
        if (project == null) {
            return;
        }
        statusLabel.setText("Đang tải...");
        FxAsync.run(() -> DashboardApi.get(project.id()), this::render);
    }

    private void render(DashboardDto d) {
        totalLabel.setText(String.valueOf(d.totalTestCases()));
        progressLabel.setText(DashboardStats.formatPercent(d.executionProgress()));
        passRateLabel.setText(DashboardStats.formatPercent(DashboardStats.passRate(d.statusCounts())));
        bugLabel.setText(String.valueOf(d.totalBugs()));
        coverageLabel.setText(DashboardStats.formatPercent(d.requirementCoverage()));

        // Moi trang thai 1 mau co dinh (khong phu thuoc thu tu); an legend mac dinh vi no to theo thu tu
        statusChart.setLegendVisible(false);
        statusChart.getData().clear();
        for (TestStatus s : List.of(TestStatus.PASS, TestStatus.FAIL, TestStatus.BLOCKED, TestStatus.NOT_RUN)) {
            long count = d.statusCounts() == null ? 0 : d.statusCounts().getOrDefault(s, 0L);
            if (count == 0) {
                continue;
            }
            PieChart.Data slice = new PieChart.Data(Vi.label(s) + " (" + count + ")", count);
            statusChart.getData().add(slice);
            paint(slice.getNode(), STATUS_COLORS.get(s), "-fx-pie-color");
        }

        severityChart.setLegendVisible(false);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Số lỗi");
        severityChart.getData().setAll(series);
        for (Map.Entry<Severity, Long> e : DashboardStats.bugsBySeverity(d.bugsBySeverity()).entrySet()) {
            XYChart.Data<String, Number> bar = new XYChart.Data<>(Vi.label(e.getKey()), e.getValue());
            series.getData().add(bar);
            paint(bar.getNode(), SEVERITY_COLORS.get(e.getKey()), "-fx-bar-fill");
        }

        memberTable.getItems().setAll(d.memberProgress() == null ? List.of() : d.memberProgress());
        statusLabel.setText("");
    }

    /** Xuat bao cao kiem thu: chon noi luu truoc, tai file o background roi ghi ra dia. */
    @FXML
    private void onExport() {
        ProjectDto project = Session.currentProject();
        if (project == null) {
            Alerts.error("Hãy chọn dự án trước (màn hình Dự án)");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu báo cáo kiểm thử");
        chooser.setInitialFileName(DashboardStats.defaultReportFileName(project.code(), LocalDate.now()));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));
        File file = chooser.showSaveDialog(exportButton.getScene().getWindow());
        if (file == null) {
            return;
        }
        exportButton.setDisable(true);
        statusLabel.setText("Đang xuất báo cáo...");
        FxAsync.run(() -> {
            try {
                Files.write(file.toPath(), DashboardApi.exportReport(project.id()));
                return file;
            } catch (IOException e) {
                throw new ApiException(0, "FILE_WRITE_ERROR",
                        "Không ghi được file " + file.getName() + ": " + e.getMessage());
            } finally {
                Platform.runLater(() -> exportButton.setDisable(false));
            }
        }, saved -> {
            statusLabel.setText("Đã lưu báo cáo: " + saved.getAbsolutePath());
            Alerts.info("Đã xuất báo cáo kiểm thử ra file:\n" + saved.getAbsolutePath());
        });
    }
}
