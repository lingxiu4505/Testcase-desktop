package com.tcm.desktop.feature.dashboard;

import com.tcm.common.dto.DashboardDto.MemberProgress;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardStatsTest {

    @Test
    void tyLePass_theoViDuSrs() {
        // SRS 3.8: 90 Pass, 25 Fail, 5 Blocked, 30 Not Run -> 90/120 = 75%
        assertEquals(75.0, DashboardStats.passRate(Map.of(TestStatus.PASS, 90L, TestStatus.FAIL, 25L,
                TestStatus.BLOCKED, 5L, TestStatus.NOT_RUN, 30L)));
        assertEquals(0.0, DashboardStats.passRate(Map.of(TestStatus.NOT_RUN, 3L)));
        assertEquals(0.0, DashboardStats.passRate(null));
        assertEquals(66.7, DashboardStats.passRate(Map.of(TestStatus.PASS, 2L, TestStatus.FAIL, 1L)));
    }

    @Test
    void tienDoThanhVien() {
        assertEquals(66.7, DashboardStats.memberPercent(new MemberProgress(1L, "A", 3, 2)));
        assertEquals(0.0, DashboardStats.memberPercent(new MemberProgress(1L, "A", 0, 0)));
        assertEquals(0.0, DashboardStats.memberPercent(null));
    }

    @Test
    void loiTheoSeverity_duMucVaDungThuTu() {
        Map<Severity, Long> m = DashboardStats.bugsBySeverity(Map.of(Severity.CRITICAL, 2L));
        assertEquals(List.of(Severity.values()), List.copyOf(m.keySet()));
        assertEquals(2L, m.get(Severity.CRITICAL));
        assertEquals(0L, m.get(Severity.BLOCKER));
        assertEquals(5, DashboardStats.bugsBySeverity(null).size());
    }

    @Test
    void dinhDangPhanTram() {
        assertEquals("80%", DashboardStats.formatPercent(80.0));
        assertEquals("66.7%", DashboardStats.formatPercent(66.7));
        assertEquals("0%", DashboardStats.formatPercent(0));
    }

    @Test
    void tenFileBaoCao() {
        LocalDate d = LocalDate.of(2026, 12, 7);
        assertEquals("bao-cao-kiem-thu-SHOP-2026-12-07.xlsx", DashboardStats.defaultReportFileName("SHOP", d));
        assertEquals("bao-cao-kiem-thu-A_B_C-2026-12-07.xlsx", DashboardStats.defaultReportFileName("A/B C", d));
        assertEquals("bao-cao-kiem-thu-du-an-2026-12-07.xlsx", DashboardStats.defaultReportFileName(" ", d));
    }
}
