package com.tcm.desktop.feature.testcase;

import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestStatus;

import java.util.Locale;

/** Nhan hien thi va tim kiem nhanh cho Test Case (dung chung man hinh Test Case va Test Run). */
public final class TestCaseTexts {

    private TestCaseTexts() {
    }

    /** Pass / Fail / Blocked / Not Run theo SRS 3.6. */
    public static String status(TestStatus s) {
        if (s == null) {
            return "";
        }
        return switch (s) {
            case PASS -> "Pass";
            case FAIL -> "Fail";
            case BLOCKED -> "Blocked";
            case NOT_RUN -> "Not Run";
        };
    }

    public static String priority(Priority p) {
        if (p == null) {
            return "";
        }
        return switch (p) {
            case LOW -> "Thấp";
            case MEDIUM -> "Trung bình";
            case HIGH -> "Cao";
            case CRITICAL -> "Khẩn cấp";
        };
    }

    public static String origin(TestCaseOrigin o) {
        if (o == null) {
            return "";
        }
        return switch (o) {
            case MANUAL -> "Thủ công";
            case AI_GENERATED -> "AI";
            case IMPORTED -> "Excel";
        };
    }

    /** Tim nhanh phia client: ma hoac ten chua tu khoa (khong phan biet hoa thuong). */
    public static boolean matches(TestCaseDto tc, String keyword) {
        String q = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return true;
        }
        return contains(tc.code(), q) || contains(tc.name(), q);
    }

    /** "TC-0001 - Dang nhap" */
    public static String title(TestCaseDto tc) {
        return tc == null ? "" : tc.code() + " - " + tc.name();
    }

    /** Noi dung chi tiet hien o khung duoi bang. */
    public static String details(TestCaseDto tc, String moduleName, String requirementLabel, String assigneeName) {
        if (tc == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        line(sb, "Test Case", title(tc));
        line(sb, "Yêu cầu", requirementLabel);
        line(sb, "Module", moduleName);
        line(sb, "Ưu tiên", priority(tc.priority()));
        line(sb, "Trạng thái", status(tc.status()));
        line(sb, "Người phụ trách", assigneeName);
        block(sb, "Điều kiện tiên quyết", tc.precondition());
        block(sb, "Các bước kiểm thử", tc.steps());
        block(sb, "Dữ liệu kiểm thử", tc.testData());
        block(sb, "Kết quả mong đợi", tc.expectedResult());
        block(sb, "Kết quả thực tế (lần chạy gần nhất)", tc.actualResult());
        return sb.toString().stripTrailing();
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(label).append(": ").append(value).append('\n');
        }
    }

    private static void block(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append('\n').append(label).append(":\n").append(value.strip()).append('\n');
        }
    }
}
