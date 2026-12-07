package com.tcm.backend.report;

import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReportServiceTest {

    @Test
    void phanTramLamTron1ChuSo_vaChia0() {
        assertThat(ReportService.percent(2, 3)).isEqualTo(66.7);
        assertThat(ReportService.percent(1, 8)).isEqualTo(12.5);
        assertThat(ReportService.percent(5, 5)).isEqualTo(100.0);
        assertThat(ReportService.percent(0, 0)).isEqualTo(0.0);
    }

    @Test
    void tyLePass_chiTinhTrenSoDaThucThi() {
        assertThat(ReportService.passRate(Map.of(TestStatus.PASS, 90L, TestStatus.FAIL, 25L,
                TestStatus.BLOCKED, 5L, TestStatus.NOT_RUN, 30L))).isEqualTo(75.0);
        assertThat(ReportService.passRate(Map.of(TestStatus.NOT_RUN, 10L))).isEqualTo(0.0);
    }
}
