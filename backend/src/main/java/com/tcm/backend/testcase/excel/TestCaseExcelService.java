package com.tcm.backend.testcase.excel;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * TV3 - Import/Export Test Case bang Excel (SRS 3.5). Cot theo bang truong du lieu SRS 3.4.
 * Lop nay chi doc/ghi file (khong truy cap DB); tra ma yeu cau, kiem tra trung ma voi DB do TestCaseService lam.
 */
@Service
public class TestCaseExcelService {

    public static final String COL_ID = "Test Case ID";
    public static final String COL_NAME = "Test Case Name";
    public static final String COL_REQUIREMENT = "Requirement ID";
    public static final String COL_PRECONDITION = "Precondition";
    public static final String COL_STEPS = "Test Steps";
    public static final String COL_DATA = "Test Data";
    public static final String COL_EXPECTED = "Expected Result";
    public static final String COL_ACTUAL = "Actual Result";
    public static final String COL_PRIORITY = "Priority";
    public static final String COL_STATUS = "Status";

    static final String[] HEADERS = {
            COL_ID, COL_NAME, COL_REQUIREMENT, COL_PRECONDITION, COL_STEPS,
            COL_DATA, COL_EXPECTED, COL_ACTUAL, COL_PRIORITY, COL_STATUS
    };
    /** Cot bat buoc khi import (Actual Result / Status la ket qua thuc thi -> bo qua khi import). */
    static final List<String> REQUIRED_HEADERS = List.of(COL_NAME, COL_STEPS, COL_EXPECTED);

    public static final int MAX_ROWS = 1000;
    public static final int MAX_CODE_LENGTH = 30;
    public static final int MAX_NAME_LENGTH = 255;
    /** Gioi han ky tu cua 1 o Excel. */
    private static final int MAX_CELL_LENGTH = 32_767;

    /** 1 dong hop le doc tu file. rowNumber la so dong hien thi trong Excel (bat dau tu 1). */
    public record ImportRow(int rowNumber, String code, String name, String requirementCode, String precondition,
                            String steps, String testData, String expectedResult, Priority priority) {
    }

    /** Ket qua doc file: cac dong hop le + thong bao loi theo dong ("Dong 5: ..."). */
    public record ParseResult(List<ImportRow> rows, List<String> errors) {
        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }

    public byte[] export(List<TestCaseDto> cases) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Test Cases");
            CellStyle bold = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            bold.setFont(font);
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(bold);
            }
            int r = 1;
            for (TestCaseDto tc : cases) {
                Row row = sheet.createRow(r++);
                String[] values = {
                        tc.code(), tc.name(), tc.requirementCode(), tc.precondition(), tc.steps(),
                        tc.testData(), tc.expectedResult(), tc.actualResult(),
                        tc.priority() == null ? "" : tc.priority().name(),
                        tc.status() == null ? "" : tc.status().name()
                };
                for (int c = 0; c < values.length; c++) {
                    row.createCell(c).setCellValue(cellText(values[c]));
                }
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
                // cot noi dung dai (buoc kiem thu...) khong de rong qua man hinh
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i), 60 * 256));
            }
            sheet.createFreezePane(0, 1);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không tạo được file Excel", e);
        }
    }

    /**
     * Doc sheet dau tien. Dong 1 la tieu de; cot tim theo ten tieu de (khong phu thuoc thu tu,
     * khong phan biet hoa thuong/khoang trang). Dong trong hoan toan bi bo qua; dong thieu du lieu
     * bat buoc hoac sai dinh dang duoc bao loi kem so dong - khong bo qua im lang.
     */
    public ParseResult parse(InputStream in) {
        try (Workbook wb = WorkbookFactory.create(in)) {
            return parse(wb.getSheetAt(0));
        } catch (IOException | RuntimeException e) {
            throw BusinessException.badRequest("IMPORT_FAILED",
                    "File Excel không hợp lệ (chỉ hỗ trợ .xlsx/.xls có dòng tiêu đề)");
        }
    }

    private ParseResult parse(Sheet sheet) {
        DataFormatter fmt = new DataFormatter();
        List<String> errors = new ArrayList<>();
        Row header = sheet.getRow(sheet.getFirstRowNum());
        Map<String, Integer> columns = header == null ? Map.of() : columns(header, fmt);
        List<String> missing = REQUIRED_HEADERS.stream().filter(h -> !columns.containsKey(normalize(h))).toList();
        if (!missing.isEmpty()) {
            errors.add("Thiếu cột bắt buộc ở dòng tiêu đề: " + String.join(", ", missing));
            return new ParseResult(List.of(), errors);
        }

        List<ImportRow> rows = new ArrayList<>();
        Set<String> codesInFile = new HashSet<>();
        for (int i = header.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            Map<String, String> v = new HashMap<>();
            for (String h : HEADERS) {
                Integer idx = columns.get(normalize(h));
                v.put(h, idx == null ? "" : text(fmt, row.getCell(idx)));
            }
            if (v.entrySet().stream().filter(e -> !e.getKey().equals(COL_ACTUAL) && !e.getKey().equals(COL_STATUS))
                    .allMatch(e -> e.getValue().isEmpty())) {
                continue;   // dong trong
            }
            if (rows.size() + errors.size() >= MAX_ROWS) {
                errors.add("File vượt quá " + MAX_ROWS + " Test Case - hãy chia nhỏ file");
                break;
            }
            int rowNumber = i + 1;
            List<String> problems = new ArrayList<>();
            String code = v.get(COL_ID);
            String name = v.get(COL_NAME);
            if (name.isEmpty()) {
                problems.add("thiếu " + COL_NAME);
            } else if (name.length() > MAX_NAME_LENGTH) {
                problems.add(COL_NAME + " tối đa " + MAX_NAME_LENGTH + " ký tự");
            }
            if (v.get(COL_STEPS).isEmpty()) {
                problems.add("thiếu " + COL_STEPS);
            }
            if (v.get(COL_EXPECTED).isEmpty()) {
                problems.add("thiếu " + COL_EXPECTED);
            }
            if (code.length() > MAX_CODE_LENGTH) {
                problems.add(COL_ID + " tối đa " + MAX_CODE_LENGTH + " ký tự");
            } else if (!code.isEmpty() && !codesInFile.add(code.toUpperCase(Locale.ROOT))) {
                problems.add(COL_ID + " '" + code + "' bị trùng trong file");
            }
            Priority priority = Priority.MEDIUM;
            String rawPriority = v.get(COL_PRIORITY);
            if (!rawPriority.isEmpty()) {
                try {
                    priority = Priority.valueOf(rawPriority.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    problems.add(COL_PRIORITY + " '" + rawPriority + "' không hợp lệ ("
                            + Arrays.stream(Priority.values()).map(Enum::name).collect(Collectors.joining(", ")) + ")");
                }
            }
            if (!problems.isEmpty()) {
                errors.add("Dòng " + rowNumber + ": " + String.join("; ", problems));
                continue;
            }
            rows.add(new ImportRow(rowNumber, blankToNull(code), name, blankToNull(v.get(COL_REQUIREMENT)),
                    blankToNull(v.get(COL_PRECONDITION)), v.get(COL_STEPS), blankToNull(v.get(COL_DATA)),
                    v.get(COL_EXPECTED), priority));
        }
        if (rows.isEmpty() && errors.isEmpty()) {
            errors.add("File không có Test Case nào");
        }
        return new ParseResult(rows, errors);
    }

    private static Map<String, Integer> columns(Row header, DataFormatter fmt) {
        Map<String, Integer> columns = new HashMap<>();
        for (Cell cell : header) {
            String key = normalize(text(fmt, cell));
            if (!key.isEmpty()) {
                columns.putIfAbsent(key, cell.getColumnIndex());
            }
        }
        return columns;
    }

    /** "Test Case ID", "test_case_id", "TESTCASEID" -> "testcaseid". */
    static String normalize(String header) {
        return header.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static String text(DataFormatter fmt, Cell cell) {
        return cell == null ? "" : fmt.formatCellValue(cell).strip();
    }

    private static String cellText(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > MAX_CELL_LENGTH ? s.substring(0, MAX_CELL_LENGTH) : s;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
