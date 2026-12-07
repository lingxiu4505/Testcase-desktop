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
        assertTrue(errors.get(0).contains("Ma Test Case toi da 30"));
        assertTrue(errors.contains("Nhap ten Test Case"));
        assertTrue(errors.contains("Nhap cac buoc kiem thu"));
        assertTrue(errors.contains("Nhap ket qua mong doi"));
        assertEquals(List.of("Ten Test Case toi da 255 ky tu"), TestCaseForm.validate(null, "a".repeat(256), "s", "e"));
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
        assertTrue(d.startsWith("Test Case: TC-0001 - Dang nhap\nYeu cau: REQ-01 - Dang nhap\nModule: Tai khoan / Dang nhap"));
        assertTrue(d.contains("Cac buoc kiem thu:\n1. Mo\n2. Nhap"));
        assertFalse(d.contains("Nguoi phu trach"));
        assertFalse(d.contains("Du lieu kiem thu"));
        assertEquals("", TestCaseTexts.details(null, null, null, null));
    }

    @Test
    void choice_timTheoGiaTri_khongThayThiLayMucDau() {
        List<Choice<Priority>> choices = Choice.list("(Tat ca)", List.of(Priority.LOW, Priority.HIGH), Enum::name);
        assertEquals(3, choices.size());
        assertNull(choices.get(0).value());
        assertEquals("HIGH", Choice.find(choices, Priority.HIGH).toString());
        assertEquals("(Tat ca)", Choice.find(choices, Priority.CRITICAL).label());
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
        assertEquals(List.of("(Bo phan cong)", "Pham Minh (pm)", "Tran Thu (tester)"),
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
}
