package com.tcm.desktop.feature.testcase;

import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.api.TestCaseApi;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Logic thuan cua man hinh Test Case: validate form, nhan hien thi, tim nhanh, bo loc, lua chon. */
class TestCaseLogicTest {

    @Test
    void formHopLe_vaMaDeTrongDuocPhep() {
        assertTrue(TestCaseForm.validate("", "Dang nhap", "1. Mo", "OK").isEmpty());
        assertTrue(TestCaseForm.validate(null, "Dang nhap", "1. Mo", "OK").isEmpty());
    }

    @Test
    void formThieuTruongBatBuoc_vaQuaDai() {
        List<String> errors = TestCaseForm.validate("X".repeat(31), " ", "", null);
        assertEquals(4, errors.size());
        assertTrue(errors.get(0).contains("Mã Test Case tối đa 30"));
        assertTrue(errors.contains("Nhập tên Test Case"));
        assertTrue(errors.contains("Nhập các bước kiểm thử"));
        assertTrue(errors.contains("Nhập kết quả mong đợi"));
        assertEquals(List.of("Tên Test Case tối đa 255 ký tự"), TestCaseForm.validate(null, "a".repeat(256), "s", "e"));
    }

    @Test
    void clean_boKhoangTrang() {
        assertNull(TestCaseForm.clean("   "));
        assertEquals("abc", TestCaseForm.clean("  abc \n"));
    }

    @Test
    void nhanHienThi() {
        assertEquals("Not Run", TestCaseTexts.status(TestStatus.NOT_RUN));
        assertEquals("Blocked", TestCaseTexts.status(TestStatus.BLOCKED));
        assertEquals("", TestCaseTexts.status(null));
        assertEquals("Cao", TestCaseTexts.priority(Priority.HIGH));
        assertEquals("Excel", TestCaseTexts.origin(TestCaseOrigin.IMPORTED));
        assertEquals("TC-0001 - Dang nhap", TestCaseTexts.title(tc()));
    }

    @Test
    void timNhanh_theoMaHoacTen() {
        assertTrue(TestCaseTexts.matches(tc(), "tc-0001"));
        assertTrue(TestCaseTexts.matches(tc(), " DANG "));
        assertTrue(TestCaseTexts.matches(tc(), ""));
        assertFalse(TestCaseTexts.matches(tc(), "bao cao"));
    }

    @Test
    void chiTiet_boQuaTruongTrong() {
        String d = TestCaseTexts.details(tc(), "Tai khoan / Dang nhap", "REQ-01 - Dang nhap", null);
        assertTrue(d.startsWith("Test Case: TC-0001 - Dang nhap\nYêu cầu: REQ-01 - Dang nhap\nModule: Tai khoan / Dang nhap"));
        assertTrue(d.contains("Các bước kiểm thử:\n1. Mo\n2. Nhap"));
        assertFalse(d.contains("Người phụ trách"));
        assertFalse(d.contains("Dữ liệu kiểm thử"));
        assertEquals("", TestCaseTexts.details(null, null, null, null));
    }

    @Test
    void choice_timTheoGiaTri_khongThayThiLayMucDau() {
        List<Choice<Priority>> choices = Choice.list("(Tất cả)", List.of(Priority.LOW, Priority.HIGH), Enum::name);
        assertEquals(3, choices.size());
        assertNull(choices.get(0).value());
        assertEquals("HIGH", Choice.find(choices, Priority.HIGH).toString());
        assertEquals("(Tất cả)", Choice.find(choices, Priority.CRITICAL).label());
        assertNull(Choice.find(List.<Choice<Long>>of(), 1L));
    }

    @Test
    void boLocNguoiPhuTrach_chuaPhanCong() {
        TestCaseApi.Filter f = TestCasesController.filter(" dang ", 2L, Priority.LOW, TestStatus.PASS,
                TestCasesController.UNASSIGNED);
        assertEquals("dang", f.keyword());
        assertTrue(f.unassigned());
        assertNull(f.assigneeId());

        TestCaseApi.Filter g = TestCasesController.filter("", null, null, null, 9L);
        assertNull(g.keyword());
        assertFalse(g.unassigned());
        assertEquals(9L, g.assigneeId());
        assertEquals(TestCaseApi.Filter.none(), TestCasesController.filter(null, null, null, null, null));
    }

    @Test
    void luaChonNguoiPhuTrach() {
        List<UserDto> members = List.of(
                new UserDto(1L, "pm", "pm@x", "Pham Minh", Role.PROJECT_MANAGER, true),
                new UserDto(2L, "tester", "t@x", "Tran Thu", Role.TESTER, true),
                new UserDto(3L, "dev", "d@x", "Do Van", Role.DEVELOPER, true),
                new UserDto(4L, "old", "o@x", "Nghi Viec", Role.TESTER, false));

        List<Choice<Long>> assign = TestCaseDialogs.assigneeChoices(members);
        assertEquals(List.of("(Bỏ phân công)", "Pham Minh (pm)", "Tran Thu (tester)"),
                assign.stream().map(Choice::label).toList());
        assertNull(assign.get(0).value());

        List<Choice<Long>> filter = TestCasesController.assigneeFilterChoices(members);
        assertNull(filter.get(0).value());
        assertEquals(TestCasesController.UNASSIGNED, filter.get(1).value());
        assertEquals(6, filter.size());
    }

    private static TestCaseDto tc() {
        return new TestCaseDto(1L, "TC-0001", "Dang nhap", 5L, "REQ-01", 2L, null, "1. Mo\n2. Nhap", null,
                "Vao trang chu", null, Priority.HIGH, TestStatus.NOT_RUN, null, null, TestCaseOrigin.MANUAL,
                ReviewStatus.APPROVED, null);
    }

    private static TestCaseDto ofAssignee(Long assigneeId) {
        return new TestCaseDto(1L, "TC-0001", "Dang nhap", 5L, "REQ-01", 2L, null, "1. Mo", null,
                "Vao trang chu", null, Priority.HIGH, TestStatus.NOT_RUN, null, null, TestCaseOrigin.MANUAL,
                ReviewStatus.APPROVED, assigneeId);
    }

    @Test
    void nutNhanViec_chiBatKhiChuaAiPhuTrach() {
        Long me = 7L;
        assertTrue(TestCasesController.canClaim(List.of(ofAssignee(null)), me));
        assertTrue(TestCasesController.canClaim(List.of(ofAssignee(null), ofAssignee(me)), me));
        assertFalse(TestCasesController.canClaim(List.of(ofAssignee(me)), me), "da la cua minh het -> khong can nhan");
        assertFalse(TestCasesController.canClaim(List.of(ofAssignee(null), ofAssignee(9L)), me), "co dong cua nguoi khac");
        assertFalse(TestCasesController.canClaim(List.of(), me));
        assertFalse(TestCasesController.canClaim(List.of(ofAssignee(null)), null));
    }

    @Test
    void nutTraLai_chiBatKhiTatCaLaCuaMinh() {
        Long me = 7L;
        assertTrue(TestCasesController.canRelease(List.of(ofAssignee(me), ofAssignee(me)), me));
        assertFalse(TestCasesController.canRelease(List.of(ofAssignee(me), ofAssignee(null)), me));
        assertFalse(TestCasesController.canRelease(List.of(ofAssignee(9L)), me));
        assertFalse(TestCasesController.canRelease(List.of(), me));
    }

    @Test
    void bangRong_dangLoc_nhacXoaLoc() {
        assertTrue(TestCasesController.emptyMessage(true).contains("Xóa lọc"));
        assertFalse(TestCasesController.emptyMessage(false).contains("Xóa lọc"));
        assertTrue(TestCasesController.emptyMessage(false).contains("sinh bằng AI"));
    }
}
