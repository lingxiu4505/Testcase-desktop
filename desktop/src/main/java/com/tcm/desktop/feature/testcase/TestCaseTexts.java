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
            case LOW -> "Thap";
            case MEDIUM -> "Trung binh";
            case HIGH -> "Cao";
            case CRITICAL -> "Khan cap";
        };
    }

    public static String origin(TestCaseOrigin o) {
        if (o == null) {
            return "";
        }
        return switch (o) {
            case MANUAL -> "Thu cong";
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
        line(sb, "Yeu cau", requirementLabel);
        line(sb, "Module", moduleName);
        line(sb, "Uu tien", priority(tc.priority()));
        line(sb, "Trang thai", status(tc.status()));
        line(sb, "Nguoi phu trach", assigneeName);
        block(sb, "Dieu kien tien quyet", tc.precondition());
        block(sb, "Cac buoc kiem thu", tc.steps());
        block(sb, "Du lieu kiem thu", tc.testData());
        block(sb, "Ket qua mong doi", tc.expectedResult());
        block(sb, "Ket qua thuc te (lan chay gan nhat)", tc.actualResult());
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
