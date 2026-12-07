package com.tcm.desktop.feature.dashboard;

import com.tcm.common.dto.DashboardDto.MemberProgress;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tinh toan hien thi cho Dashboard (ham thuan, de unit test). */
public final class DashboardStats {

    private DashboardStats() {
    }

    /** Ty le Pass tren so Test Case da thuc thi (Pass + Fail + Blocked), lam tron 1 chu so. */
    public static double passRate(Map<TestStatus, Long> statusCounts) {
        if (statusCounts == null) {
            return 0;
        }
        long pass = statusCounts.getOrDefault(TestStatus.PASS, 0L);
        long executed = pass + statusCounts.getOrDefault(TestStatus.FAIL, 0L)
                + statusCounts.getOrDefault(TestStatus.BLOCKED, 0L);
        return percent(pass, executed);
    }

    /** % Test Case da thuc thi cua 1 thanh vien. */
    public static double memberPercent(MemberProgress m) {
        return m == null ? 0 : percent(m.executed(), m.assigned());
    }

    /** So loi theo severity, du ca muc chua co loi (0), thu tu nhe -> nang. */
    public static Map<Severity, Long> bugsBySeverity(Map<Severity, Long> raw) {
        Map<Severity, Long> out = new LinkedHashMap<>();
        for (Severity s : Severity.values()) {
            out.put(s, raw == null ? 0L : raw.getOrDefault(s, 0L));
        }
        return out;
    }

    /** "66.7%"; so nguyen thi bo phan thap phan: "80%". */
    public static String formatPercent(double value) {
        return value == Math.rint(value) ? (long) value + "%" : value + "%";
    }

    /** Ten file goi y khi luu bao cao: bao-cao-kiem-thu-<ma du an>-<ngay>.xlsx (bo ky tu khong hop le). */
    public static String defaultReportFileName(String projectCode, LocalDate date) {
        String code = projectCode == null || projectCode.isBlank() ? "du-an"
                : projectCode.strip().replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        return "bao-cao-kiem-thu-" + code + "-" + date + ".xlsx";
    }

    static double percent(long part, long whole) {
        return whole == 0 ? 0 : Math.round(part * 1000.0 / whole) / 10.0;
    }
}
