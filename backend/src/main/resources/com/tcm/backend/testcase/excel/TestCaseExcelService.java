package com.tcm.backend.testcase.excel;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestStatus;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** TV3 - Import/Export Test Case bang Excel (SRS 3.5). Cot theo bang truong du lieu SRS 3.4. */
@Service
public class TestCaseExcelService {

    static final String[] HEADERS = {
            "Test Case ID", "Test Case Name", "Requirement ID", "Precondition", "Test Steps",
            "Test Data", "Expected Result", "Actual Result", "Priority", "Status"
    };

    public byte[] export(List<TestCaseDto> cases) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Test Cases");
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                header.createCell(i).setCellValue(HEADERS[i]);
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
                    row.createCell(c).setCellValue(values[c] == null ? "" : values[c]);
                }
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Khong tao duoc file Excel", e);
        }
    }

    public List<TestCaseDto> parse(MultipartFile file) {
        DataFormatter fmt = new DataFormatter();
        List<TestCaseDto> result = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue;
                }
                String name = text(fmt, row.getCell(1));
                if (name.isBlank()) {
                    continue;
                }
                // TODO(TV3): map cot "Requirement ID" (ma yeu cau) -> requirementId
                result.add(new TestCaseDto(null, blankToNull(text(fmt, row.getCell(0))), name, null, null, null,
                        text(fmt, row.getCell(3)), text(fmt, row.getCell(4)), text(fmt, row.getCell(5)),
                        text(fmt, row.getCell(6)), null, priority(text(fmt, row.getCell(8))),
                        TestStatus.NOT_RUN, null, null, TestCaseOrigin.IMPORTED, ReviewStatus.APPROVED, null));
            }
        } catch (IOException e) {
            throw BusinessException.badRequest("IMPORT_FAILED", "File Excel khong hop le");
        }
        return result;
    }

    private static String text(DataFormatter fmt, Cell cell) {
        return cell == null ? "" : fmt.formatCellValue(cell).trim();
    }

    private static String blankToNull(String s) {
        return s.isBlank() ? null : s;
    }

    private static Priority priority(String s) {
        try {
            return Priority.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Priority.MEDIUM;
        }
    }
}
