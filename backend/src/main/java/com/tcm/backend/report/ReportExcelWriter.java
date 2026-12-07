package com.tcm.backend.report;

import com.tcm.common.dto.DashboardDto;
import com.tcm.common.dto.DashboardDto.MemberProgress;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Ghi bao cao kiem thu ra Excel (Apache POI) - 3 sheet: Tong quan, Test Case, Bug (SRS 3.8).
 * Lop thuan, khong phu thuoc Spring/JPA.
 */
final class ReportExcelWriter {

    static final String SHEET_OVERVIEW = "Tong quan";
    static final String SHEET_TEST_CASES = "Test Case";
    static final String SHEET_BUGS = "Bug";

    /** Excel gioi han 32767 ky tu / o. */
    private static final int MAX_CELL_TEXT = 32_000;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private ReportExcelWriter() {
    }

    static byte[] write(ReportData data) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            writeOverview(wb.createSheet(SHEET_OVERVIEW), data, styles);
            writeTestCases(wb.createSheet(SHEET_TEST_CASES), data, styles);
            writeBugs(wb.createSheet(SHEET_BUGS), data, styles);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Khong tao duoc file bao cao", e);
        }
    }

    // ------------------------------------------------------------------ Sheet Tong quan

    private static void writeOverview(Sheet sheet, ReportData data, Styles styles) {
        DashboardDto d = data.dashboard();
        int r = 0;
        Row title = sheet.createRow(r++);
        text(title, 0, "BAO CAO KIEM THU", styles.title);
        r = pair(sheet, r, "Du an", data.projectCode() + " - " + data.projectName());
        r = pair(sheet, r, "Nguoi xuat", data.exportedBy());
        r = pair(sheet, r, "Thoi diem xuat", format(data.exportedAt()));
        r++;

        r = header(sheet, r, styles, "Chi so", "Gia tri");
        r = pair(sheet, r, "Tong so Test Case", d.totalTestCases());
        r = pair(sheet, r, "Tien do thuc thi (%)", d.executionProgress());
        r = pair(sheet, r, "Ty le Pass tren so da thuc thi (%)", data.passRate());
        r = pair(sheet, r, "Tong so loi", d.totalBugs());
        r = pair(sheet, r, "Do bao phu yeu cau (%)", d.requirementCoverage());
        r++;

        r = header(sheet, r, styles, "Trang thai thuc thi", "So Test Case");
        for (TestStatus s : TestStatus.values()) {
            r = pair(sheet, r, s.name(), d.statusCounts() == null ? 0 : d.statusCounts().getOrDefault(s, 0L));
        }
        r++;

        r = header(sheet, r, styles, "Muc do nghiem trong", "So loi");
        for (Severity s : Severity.values()) {
            r = pair(sheet, r, s.name(), d.bugsBySeverity() == null ? 0 : d.bugsBySeverity().getOrDefault(s, 0L));
        }
        r++;

        r = header(sheet, r, styles, "Thanh vien", "Duoc giao", "Da thuc thi", "Tien do (%)");
        if (d.memberProgress() != null) {
            for (MemberProgress m : d.memberProgress()) {
                Row row = sheet.createRow(r++);
                text(row, 0, m.fullName(), null);
                row.createCell(1).setCellValue(m.assigned());
                row.createCell(2).setCellValue(m.executed());
                row.createCell(3).setCellValue(m.assigned() == 0 ? 0 : Math.round(m.executed() * 1000.0 / m.assigned()) / 10.0);
            }
        }
        autoSize(sheet, 4);
    }

    // ------------------------------------------------------------------ Sheet Test Case

    private static void writeTestCases(Sheet sheet, ReportData data, Styles styles) {
        int r = header(sheet, 0, styles, "Ma", "Ten Test Case", "Yeu cau", "Uu tien", "Trang thai",
                "Nguoi duoc giao", "Ket qua thuc te");
        for (ReportData.TestCaseRow tc : data.testCases()) {
            Row row = sheet.createRow(r++);
            text(row, 0, tc.code(), null);
            text(row, 1, tc.name(), null);
            text(row, 2, tc.requirementCode(), null);
            text(row, 3, tc.priority(), null);
            text(row, 4, tc.status(), null);
            text(row, 5, tc.assignee(), null);
            text(row, 6, tc.actualResult(), null);
        }
        sheet.createFreezePane(0, 1);
        autoSize(sheet, 7);
    }

    // ------------------------------------------------------------------ Sheet Bug

    private static void writeBugs(Sheet sheet, ReportData data, Styles styles) {
        int r = header(sheet, 0, styles, "Ma", "Tieu de", "Severity", "Priority", "Trang thai",
                "Test Case", "Nguoi bao loi", "Nguoi xu ly", "Ngay tao");
        for (ReportData.BugRow b : data.bugs()) {
            Row row = sheet.createRow(r++);
            text(row, 0, b.code(), null);
            text(row, 1, b.title(), null);
            text(row, 2, b.severity(), null);
            text(row, 3, b.priority(), null);
            text(row, 4, b.status(), null);
            text(row, 5, b.testCaseCode(), null);
            text(row, 6, b.reporter(), null);
            text(row, 7, b.assignee(), null);
            text(row, 8, format(b.createdAt()), null);
        }
        sheet.createFreezePane(0, 1);
        autoSize(sheet, 9);
    }

    // ------------------------------------------------------------------ Tien ich

    private static int header(Sheet sheet, int r, Styles styles, String... titles) {
        Row row = sheet.createRow(r);
        for (int i = 0; i < titles.length; i++) {
            text(row, i, titles[i], styles.header);
        }
        return r + 1;
    }

    private static int pair(Sheet sheet, int r, String label, String value) {
        Row row = sheet.createRow(r);
        text(row, 0, label, null);
        text(row, 1, value, null);
        return r + 1;
    }

    private static int pair(Sheet sheet, int r, String label, double value) {
        Row row = sheet.createRow(r);
        text(row, 0, label, null);
        row.createCell(1).setCellValue(value);
        return r + 1;
    }

    private static void text(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        if (value != null) {
            cell.setCellValue(value.length() > MAX_CELL_TEXT ? value.substring(0, MAX_CELL_TEXT) + "..." : value);
        }
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    private static String format(Instant t) {
        return t == null ? "" : TIME_FORMAT.format(t);
    }

    /**
     * Dat do rong cot theo do dai chu dai nhat (gioi han 10..80 ky tu).
     * Khong dung Sheet.autoSizeColumn vi can font AWT - de loi tren may chu headless.
     */
    private static void autoSize(Sheet sheet, int columns) {
        int[] max = new int[columns];
        for (Row row : sheet) {
            for (int i = 0; i < columns; i++) {
                Cell cell = row.getCell(i);
                if (cell != null) {
                    String s = cell.getCellType() == CellType.NUMERIC
                            ? String.valueOf(cell.getNumericCellValue()) : cell.getStringCellValue();
                    // o tieu de lon (dong 0 sheet Tong quan) khong tinh
                    if (!(row.getRowNum() == 0 && SHEET_OVERVIEW.equals(sheet.getSheetName()))) {
                        max[i] = Math.max(max[i], s.length());
                    }
                }
            }
        }
        for (int i = 0; i < columns; i++) {
            sheet.setColumnWidth(i, Math.min(80, Math.max(10, max[i] + 2)) * 256);
        }
    }

    private static final class Styles {
        final CellStyle title;
        final CellStyle header;

        Styles(Workbook wb) {
            Font bold = wb.createFont();
            bold.setBold(true);
            header = wb.createCellStyle();
            header.setFont(bold);

            Font big = wb.createFont();
            big.setBold(true);
            big.setFontHeightInPoints((short) 14);
            title = wb.createCellStyle();
            title.setFont(big);
        }
    }
}
