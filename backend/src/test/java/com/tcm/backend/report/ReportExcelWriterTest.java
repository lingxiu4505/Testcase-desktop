package com.tcm.backend.report;

import com.tcm.common.dto.DashboardDto;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReportExcelWriterTest {

    @Test
    void ghiDu3SheetVoiSoLieu() throws Exception {
        DashboardDto d = new DashboardDto(4, 75.0, 2, 50.0,
                Map.of(TestStatus.PASS, 2L, TestStatus.FAIL, 1L, TestStatus.NOT_RUN, 1L),
                Map.of(Severity.CRITICAL, 1L, Severity.MINOR, 1L),
                List.of(new DashboardDto.MemberProgress(5L, "Tester A", 3, 2)));
        ReportData data = new ReportData("P01", "Shop", "Quan ly", Instant.parse("2026-01-02T03:04:05Z"), d, 66.7,
                List.of(new ReportData.TestCaseRow("TC-0001", "Dang nhap", "REQ-001", "HIGH", "FAIL", "Tester A",
                        "Bao loi")),
                List.of(new ReportData.BugRow("BUG-0001", "Loi dang nhap", "CRITICAL", "HIGH", "NEW", "TC-0001",
                        "Tester A", null, Instant.parse("2026-01-02T03:04:05Z"))));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(ReportExcelWriter.write(data)))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(3);
            Sheet overview = wb.getSheet(ReportExcelWriter.SHEET_OVERVIEW);
            List<String> labels = column0(overview);
            assertThat(labels).contains("BAO CAO KIEM THU", "Tong so Test Case", "Tong so loi", "PASS", "CRITICAL",
                    "Tester A");
            assertThat(valueOf(overview, "Du an")).isEqualTo("P01 - Shop");
            assertThat(numberOf(overview, "Tong so Test Case")).isEqualTo(4);
            assertThat(numberOf(overview, "Ty le Pass tren so da thuc thi (%)")).isEqualTo(66.7);
            assertThat(numberOf(overview, "CRITICAL")).isEqualTo(1);
            assertThat(numberOf(overview, "BLOCKER")).isEqualTo(0);
            assertThat(numberOf(overview, "BLOCKED")).isEqualTo(0);
            Row member = rowOf(overview, "Tester A");
            assertThat(member.getCell(1).getNumericCellValue()).isEqualTo(3);
            assertThat(member.getCell(3).getNumericCellValue()).isEqualTo(66.7);

            Sheet tcs = wb.getSheet(ReportExcelWriter.SHEET_TEST_CASES);
            assertThat(tcs.getLastRowNum()).isEqualTo(1);
            assertThat(tcs.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Ma");
            assertThat(tcs.getRow(1).getCell(0).getStringCellValue()).isEqualTo("TC-0001");
            assertThat(tcs.getRow(1).getCell(4).getStringCellValue()).isEqualTo("FAIL");

            Sheet bugs = wb.getSheet(ReportExcelWriter.SHEET_BUGS);
            assertThat(bugs.getRow(1).getCell(0).getStringCellValue()).isEqualTo("BUG-0001");
            assertThat(bugs.getRow(1).getCell(5).getStringCellValue()).isEqualTo("TC-0001");
            assertThat(bugs.getRow(1).getCell(7).getStringCellValue()).isEmpty();
        }
    }

    @Test
    void duAnRong_vanXuatDuoc() throws Exception {
        DashboardDto d = new DashboardDto(0, 0, 0, 0, Map.of(), Map.of(), List.of());
        ReportData data = new ReportData("P", "Rong", "A", Instant.now(), d, 0, List.of(), List.of());
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(ReportExcelWriter.write(data)))) {
            assertThat(wb.getSheet(ReportExcelWriter.SHEET_BUGS).getLastRowNum()).isZero();
        }
    }

    static List<String> column0(Sheet sheet) {
        List<String> out = new ArrayList<>();
        for (Row row : sheet) {
            if (row.getCell(0) != null) {
                out.add(row.getCell(0).getStringCellValue());
            }
        }
        return out;
    }

    static Row rowOf(Sheet sheet, String label) {
        for (Row row : sheet) {
            if (row.getCell(0) != null && label.equals(row.getCell(0).getStringCellValue())) {
                return row;
            }
        }
        throw new AssertionError("Khong thay dong " + label);
    }

    static String valueOf(Sheet sheet, String label) {
        return rowOf(sheet, label).getCell(1).getStringCellValue();
    }

    static double numberOf(Sheet sheet, String label) {
        return rowOf(sheet, label).getCell(1).getNumericCellValue();
    }
}
