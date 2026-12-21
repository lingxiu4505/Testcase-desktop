package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.Severity;

import java.util.List;

/** Dien san Bug Report tu Test Case bi Fail (SRS 3.7 - tao Bug tu Test Case that bai). */
public final class BugDraft {

    static final int MAX_TITLE_LENGTH = 255;

    private BugDraft() {
    }

    /**
     * @param imageCount so minh chung (anh / video) cua ket qua (chi de ghi chu trong mo ta)
     */
    public static BugDto from(long projectId, TestCaseDto tc, TestResultDto result, String runName, int imageCount) {
        Priority priority = tc.priority() == null ? Priority.MEDIUM : tc.priority();
        return new BugDto(null, projectId, null,
                title(tc),
                description(tc, result, runName, imageCount),
                steps(tc),
                severityFor(priority),
                priority,
                null,
                tc.id(),
                result == null ? null : result.id(),
                null, null, List.of());
    }

    /** Muc do nghiem trong goi y theo uu tien cua Test Case; nguoi dung chinh lai duoc. */
    static Severity severityFor(Priority priority) {
        return switch (priority) {
            case CRITICAL -> Severity.CRITICAL;
            case HIGH, MEDIUM -> Severity.MAJOR;
            case LOW -> Severity.MINOR;
        };
    }

    static String title(TestCaseDto tc) {
        String t = "[" + tc.code() + "] " + tc.name() + " - thất bại";
        return t.length() > MAX_TITLE_LENGTH ? t.substring(0, MAX_TITLE_LENGTH - 3) + "..." : t;
    }

    static String description(TestCaseDto tc, TestResultDto result, String runName, int imageCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("Phát hiện khi thực thi Test Case ").append(tc.code());
        if (runName != null && !runName.isBlank()) {
            sb.append(" trong đợt kiểm thử \"").append(runName).append('"');
        }
        sb.append(".\n\nKết quả mong đợi:\n").append(nullToDash(tc.expectedResult()));
        sb.append("\n\nKết quả thực tế:\n").append(nullToDash(result == null ? null : result.actualResult()));
        if (result != null && result.note() != null && !result.note().isBlank()) {
            sb.append("\n\nGhi chú của Tester:\n").append(result.note().strip());
        }
        if (result != null && imageCount > 0) {
            sb.append("\n\nMinh chứng: ").append(imageCount)
                    .append(" tệp (ảnh/video) đính kèm ở kết quả thực thi #").append(result.id());
        }
        return sb.toString();
    }

    static String steps(TestCaseDto tc) {
        StringBuilder sb = new StringBuilder();
        if (tc.precondition() != null && !tc.precondition().isBlank()) {
            sb.append("Điều kiện tiên quyết:\n").append(tc.precondition().strip()).append("\n\n");
        }
        sb.append("Các bước:\n").append(nullToDash(tc.steps()));
        if (tc.testData() != null && !tc.testData().isBlank()) {
            sb.append("\n\nDữ liệu kiểm thử:\n").append(tc.testData().strip());
        }
        return sb.toString();
    }

    private static String nullToDash(String s) {
        return s == null || s.isBlank() ? "-" : s.strip();
    }
}
