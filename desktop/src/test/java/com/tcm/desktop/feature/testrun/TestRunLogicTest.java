package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Logic thuan cua man hinh thuc thi: tien do, validate ket qua/dot, dien san Bug, nhan hien thi. */
class TestRunLogicTest {

    @Test
    void tienDo_demTheoTrangThai() {
        RunProgress p = RunProgress.of(List.of(result(TestStatus.PASS), result(TestStatus.PASS),
                result(TestStatus.FAIL), result(TestStatus.NOT_RUN), result(null)));

        assertEquals(5, p.total());
        assertEquals(3, p.executed());
        assertEquals(0.6, p.ratio(), 1e-9);
        assertEquals(66.7, p.passRate(), 1e-9);
        assertEquals(2, p.count(TestStatus.NOT_RUN));
        assertEquals("Đã chạy 3/5 (60%) - Pass 2, Fail 1, Blocked 0, Not Run 2", p.summary());
    }

    @Test
    void tienDo_dotRong() {
        RunProgress p = RunProgress.of(List.of());
        assertEquals(0, p.ratio());
        assertEquals(0, p.passRate());
    }

    @Test
    void ketQua_batBuocTrangThai_failCanKetQuaThucTe_chiNhanAnh() {
        assertEquals(List.of("Chọn trạng thái: Pass, Fail, Blocked hoặc Not Run"),
                ExecutionInput.validate(null, null, List.of(), null));
        assertEquals(List.of("Nhập kết quả thực tế khi Test Case bị Fail"),
                ExecutionInput.validate(TestStatus.FAIL, "  ", List.of(), null));
        assertTrue(ExecutionInput.validate(TestStatus.BLOCKED, null, List.of(Path.of("a.PNG")), List.of(10L)).isEmpty());

        List<String> errors = ExecutionInput.validate(TestStatus.PASS, null,
                List.of(Path.of("bao-cao.pdf"), Path.of("to.jpg")), List.of(1L, ExecutionInput.MAX_IMAGE_BYTES + 1));
        assertEquals(2, errors.size());
        assertTrue(errors.get(0).contains("bao-cao.pdf"));
        assertTrue(errors.get(1).contains("vượt quá 20MB"));
        // video: toi da 100MB, .mov khong ho tro
        assertTrue(ExecutionInput.validate(TestStatus.PASS, null, List.of(Path.of("quay.mp4")),
                List.of(ExecutionInput.MAX_VIDEO_BYTES)).isEmpty());
        assertEquals(List.of("'quay.mp4': video vượt quá 100MB (tệp của bạn: 100,1 MB)"),
                ExecutionInput.validate(TestStatus.PASS, null, List.of(Path.of("quay.mp4")),
                        List.of(ExecutionInput.MAX_VIDEO_BYTES + 1)));
        assertEquals(1, ExecutionInput.validate(TestStatus.PASS, null, List.of(Path.of("quay.mov")), null).size());
    }

    @Test
    void formDot() {
        assertTrue(RunForm.validate("Sprint 1", null, null, 3).isEmpty());
        assertEquals(3, RunForm.validate(" ", LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1), 0).size());
        assertEquals(List.of("Tên đợt kiểm thử tối đa 200 ký tự"), RunForm.validate("x".repeat(201), null, null, 1));
    }

    @Test
    void bugDienSanTuKetQuaFail() {
        TestCaseDto tc = new TestCaseDto(7L, "TC-0007", "Dang nhap", null, null, null, "Co tai khoan",
                "1. Nhap\n2. Bam", "admin/123", "Vao trang chu", null, Priority.HIGH, TestStatus.FAIL,
                null, null, TestCaseOrigin.MANUAL, ReviewStatus.APPROVED, null);
        TestResultDto r = new TestResultDto(70L, 3L, 7L, 5L, TestStatus.FAIL, "Loi 500", "Chi loi tren Chrome",
                Instant.now(), List.of(1L));

        BugDto bug = BugDraft.from(1L, tc, r, "Sprint 1", 2);

        assertEquals("[TC-0007] Dang nhap - thất bại", bug.title());
        assertEquals(1L, bug.projectId());
        assertEquals(7L, bug.testCaseId());
        assertEquals(70L, bug.testResultId());
        assertEquals(Severity.MAJOR, bug.severity());
        assertEquals(Priority.HIGH, bug.priority());
        assertNull(bug.status());
        assertTrue(bug.description().contains("đợt kiểm thử \"Sprint 1\""));
        assertTrue(bug.description().contains("Kết quả mong đợi:\nVao trang chu"));
        assertTrue(bug.description().contains("Kết quả thực tế:\nLoi 500"));
        assertTrue(bug.description().contains("Ghi chú của Tester:\nChi loi tren Chrome"));
        assertTrue(bug.description().contains("Minh chứng: 2 tệp"));
        assertEquals("Điều kiện tiên quyết:\nCo tai khoan\n\nCác bước:\n1. Nhap\n2. Bam\n\nDữ liệu kiểm thử:\nadmin/123",
                bug.stepsToReproduce());
    }

    @Test
    void bug_mucDoTheoUuTien_vaCatTieuDeDai() {
        assertEquals(Severity.CRITICAL, BugDraft.severityFor(Priority.CRITICAL));
        assertEquals(Severity.MINOR, BugDraft.severityFor(Priority.LOW));
        TestCaseDto tc = new TestCaseDto(1L, "TC-1", "x".repeat(300), null, null, null, null, "s", null, "e",
                null, null, null, null, null, null, null, null);
        BugDto bug = BugDraft.from(1L, tc, null, null, 0);
        assertEquals(BugDraft.MAX_TITLE_LENGTH, bug.title().length());
        assertTrue(bug.title().endsWith("..."));
        assertEquals(Priority.MEDIUM, bug.priority());
        assertNull(bug.testResultId());
        assertFalse(bug.description().contains("Minh chứng:"));
    }

    @Test
    void nhanHienThi() {
        assertEquals("Đang thực hiện", TestRunTexts.runStatus(TestRunStatus.IN_PROGRESS));
        assertEquals("", TestRunTexts.runStatus(null));
        assertEquals("02/01/2026 07:30", TestRunTexts.time(Instant.parse("2026-01-02T00:30:00Z"), ZoneId.of("Asia/Ho_Chi_Minh")));
        assertEquals("", TestRunTexts.time(null));
        assertEquals("05/03/2026", TestRunTexts.date(LocalDate.of(2026, 3, 5)));
        assertEquals("a b", ExecutionHistoryDialog.oneLine(" a\nb "));
    }

    private static TestResultDto result(TestStatus status) {
        return new TestResultDto(1L, 1L, 1L, null, status, null, null, null, List.of());
    }
}
