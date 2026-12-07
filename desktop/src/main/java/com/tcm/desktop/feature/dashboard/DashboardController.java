package com.tcm.desktop.feature.dashboard;

import com.tcm.common.dto.DashboardDto;
import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.api.DashboardApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;

/** TV4 - Dashboard (SRS 3.8). */
public class DashboardController {

    @FXML private Label totalLabel;
    @FXML private Label progressLabel;
    @FXML private Label bugLabel;
    @FXML private Label coverageLabel;
    @FXML private PieChart statusChart;

    @FXML
    private void initialize() {
        if (Session.currentProject() != null) {
            FxAsync.run(() -> DashboardApi.get(Session.currentProject().id()), this::render);
        }
    }

    private void render(DashboardDto d) {
        totalLabel.setText(String.valueOf(d.totalTestCases()));
        progressLabel.setText(d.executionProgress() + "%");
        bugLabel.setText(String.valueOf(d.totalBugs()));
        coverageLabel.setText(d.requirementCoverage() + "%");
        statusChart.getData().clear();
        for (TestStatus s : TestStatus.values()) {
            statusChart.getData().add(new PieChart.Data(s.name(), d.statusCounts().getOrDefault(s, 0L)));
        }
        // TODO(TV4): BarChart loi theo severity, bang tien do thanh vien, nut xuat bao cao
    }
}
