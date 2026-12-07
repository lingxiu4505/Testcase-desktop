package com.tcm.backend.testcase.excel;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.testcase.excel.TestCaseExcelService.ImportRow;
import com.tcm.backend.testcase.excel.TestCaseExcelService.ParseResult;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestStatus;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestCaseExcelServiceTest {

    private final TestCaseExcelService excel = new TestCaseExcelService();

    @Test
    void exportRoiImport_giuNguyenDuLieu() {
        List<TestCaseDto> cases = List.of(
                tc("TC-0001", "Dang nhap thanh cong", "REQ-001", "Da co tai khoan",
                        "1. Mo trang\n2. Nhap user/pass\n3. Bam Dang nhap", "admin / admin123",
                        "Vao trang chu", Priority.HIGH),
                tc("TC-0002", "Mat khau sai", null, null, "Nhap sai mat khau", null,
                        "Bao loi \"Sai mat khau\"", Priority.LOW));

        ParseResult result = excel.parse(new ByteArrayInputStream(excel.export(cases)));

        assertThat(result.errors()).isEmpty();
        assertThat(result.rows()).hasSize(2);
        ImportRow first = result.rows().get(0);
        assertThat(first.rowNumber()).isEqualTo(2);
        assertThat(first.code()).isEqualTo("TC-0001");
        assertThat(first.name()).isEqualTo("Dang nhap thanh cong");
        assertThat(first.requirementCode()).isEqualTo("REQ-001");
        assertThat(first.precondition()).isEqualTo("Da co tai khoan");
        assertThat(first.steps()).isEqualTo("1. Mo trang\n2. Nhap user/pass\n3. Bam Dang nhap");
        assertThat(first.testData()).isEqualTo("admin / admin123");
        assertThat(first.expectedResult()).isEqualTo("Vao trang chu");
        assertThat(first.priority()).isEqualTo(Priority.HIGH);

        ImportRow second = result.rows().get(1);
        assertThat(second.requirementCode()).isNull();
        assertThat(second.precondition()).isNull();
        assertThat(second.testData()).isNull();
        assertThat(second.expectedResult()).isEqualTo("Bao loi \"Sai mat khau\"");
        assertThat(second.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void cotTheoTenTieuDe_khongPhuThuocThuTu_vaBoQuaDongTrong() throws IOException {
        byte[] file = workbook(
                new String[]{"expected result", "TEST STEPS", "Test Case Name", "requirement_id", "Priority"},
                new String[]{"OK", "Buoc 1", "Ca 1", "REQ-9", "critical"},
                new String[]{"", "", "", "", ""},
                new String[]{"OK 2", "Buoc 2", "Ca 2", "", ""});

        ParseResult result = excel.parse(new ByteArrayInputStream(file));

        assertThat(result.errors()).isEmpty();
        assertThat(result.rows()).extracting(ImportRow::name).containsExactly("Ca 1", "Ca 2");
        assertThat(result.rows().get(0).requirementCode()).isEqualTo("REQ-9");
        assertThat(result.rows().get(0).priority()).isEqualTo(Priority.CRITICAL);
        assertThat(result.rows().get(1).priority()).isEqualTo(Priority.MEDIUM);
        assertThat(result.rows().get(1).rowNumber()).isEqualTo(4);
    }

    @Test
    void dongLoi_duocBaoKemSoDong_khongBoQuaImLang() throws IOException {
        byte[] file = workbook(
                new String[]{"Test Case ID", "Test Case Name", "Test Steps", "Expected Result", "Priority"},
                new String[]{"TC-1", "", "Buoc", "OK", ""},          // thieu ten
                new String[]{"TC-2", "Ca 2", "", "", "HIGH"},        // thieu buoc + ket qua
                new String[]{"TC-3", "Ca 3", "Buoc", "OK", "gap"},   // priority sai
                new String[]{"tc-3", "Ca 4", "Buoc", "OK", ""},      // trung ma trong file
                new String[]{"", "Ca 5", "Buoc", "OK", ""});         // hop le

        ParseResult result = excel.parse(new ByteArrayInputStream(file));

        assertThat(result.hasErrors()).isTrue();
        assertThat(result.errors()).hasSize(4);
        assertThat(result.errors().get(0)).startsWith("Dong 2:").contains("thieu Test Case Name");
        assertThat(result.errors().get(1)).startsWith("Dong 3:").contains("thieu Test Steps").contains("thieu Expected Result");
        assertThat(result.errors().get(2)).startsWith("Dong 4:").contains("Priority 'gap' khong hop le");
        assertThat(result.errors().get(3)).startsWith("Dong 5:").contains("bi trung trong file");
        assertThat(result.rows()).extracting(ImportRow::name).containsExactly("Ca 5");
    }

    @Test
    void thieuCotBatBuoc_baoLoi() throws IOException {
        byte[] file = workbook(new String[]{"Test Case Name", "Priority"}, new String[]{"Ca 1", "HIGH"});

        ParseResult result = excel.parse(new ByteArrayInputStream(file));

        assertThat(result.rows()).isEmpty();
        assertThat(result.errors()).singleElement().asString()
                .contains("Thieu cot bat buoc").contains("Test Steps").contains("Expected Result");
    }

    @Test
    void fileChiCoTieuDe_baoKhongCoTestCase() throws IOException {
        ParseResult result = excel.parse(new ByteArrayInputStream(
                workbook(new String[]{"Test Case Name", "Test Steps", "Expected Result"})));

        assertThat(result.errors()).containsExactly("File khong co Test Case nao");
    }

    @Test
    void fileKhongPhaiExcel_nemImportFailed() {
        assertThatThrownBy(() -> excel.parse(new ByteArrayInputStream("khong phai excel".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("IMPORT_FAILED");
    }

    @Test
    void normalizeTieuDe() {
        assertThat(TestCaseExcelService.normalize(" Test Case ID ")).isEqualTo("testcaseid");
        assertThat(TestCaseExcelService.normalize("test_case_id")).isEqualTo("testcaseid");
    }

    private static TestCaseDto tc(String code, String name, String reqCode, String pre, String steps, String data,
                                  String expected, Priority priority) {
        return new TestCaseDto(1L, code, name, null, reqCode, null, pre, steps, data, expected, null, priority,
                TestStatus.NOT_RUN, null, null, TestCaseOrigin.MANUAL, ReviewStatus.APPROVED, null);
    }

    private static byte[] workbook(String[]... rows) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("TC");
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < rows[r].length; c++) {
                    row.createCell(c).setCellValue(rows[r][c]);
                }
            }
            wb.write(out);
            return out.toByteArray();
        }
    }
}
