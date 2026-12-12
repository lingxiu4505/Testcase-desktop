package com.tcm.backend.report;

import com.tcm.backend.bug.Tv4TestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestStatus;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.8 - so lieu Dashboard va xuat bao cao Excel. */
class DashboardIntegrationTest extends Tv4TestSupport {

    @Test
    void soLieuDashboard() throws Exception {
        Fixture f = fixture();

        mvc.perform(as(f.tester1, get(dashboard(f.projectId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTestCases").value(6))
                .andExpect(jsonPath("$.executionProgress").value(66.7))     // 4/6 da thuc thi
                .andExpect(jsonPath("$.requirementCoverage").value(75.0))   // 3/4 yeu cau co Test Case
                .andExpect(jsonPath("$.totalBugs").value(3))
                .andExpect(jsonPath("$.statusCounts.PASS").value(2))
                .andExpect(jsonPath("$.statusCounts.FAIL").value(1))
                .andExpect(jsonPath("$.statusCounts.BLOCKED").value(1))
                .andExpect(jsonPath("$.statusCounts.NOT_RUN").value(2))
                .andExpect(jsonPath("$.bugsBySeverity.CRITICAL").value(2))
                .andExpect(jsonPath("$.bugsBySeverity.MINOR").value(1))
                .andExpect(jsonPath("$.bugsBySeverity.BLOCKER").value(0))
                // tien do thanh vien: tester1 3/3, tester3 (khong la thanh vien nhung duoc giao) 2/1,
                // tester2 la thanh vien chua duoc giao -> 0/0; PM, Developer khong co Test Case -> khong hien
                .andExpect(jsonPath("$.memberProgress", hasSize(3)))
                .andExpect(jsonPath(member(f.tester1) + ".assigned", contains(3)))
                .andExpect(jsonPath(member(f.tester1) + ".executed", contains(3)))
                .andExpect(jsonPath(member(f.tester3) + ".assigned", contains(2)))
                .andExpect(jsonPath(member(f.tester3) + ".executed", contains(1)))
                .andExpect(jsonPath(member(f.tester2) + ".assigned", contains(0)))
                .andExpect(jsonPath(member(f.tester2) + ".fullName", contains("User " + f.tester2.username())));
    }

    @Test
    void duAnRong_tatCaBang0() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        mvc.perform(as(pm, get(dashboard(projectId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTestCases").value(0))
                .andExpect(jsonPath("$.executionProgress").value(0.0))
                .andExpect(jsonPath("$.requirementCoverage").value(0.0))
                .andExpect(jsonPath("$.totalBugs").value(0))
                .andExpect(jsonPath("$.memberProgress", hasSize(0)));
    }

    @Test
    void nguoiNgoaiDuAn_khongXemDuocBaoCao() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        TestUser outsider = newUser(Role.TESTER);
        mvc.perform(as(outsider, get(dashboard(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(export(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(pm, get(dashboard(987654321L)))).andExpect(status().isNotFound());
    }

    @Test
    void xuatBaoCaoExcel() throws Exception {
        Fixture f = fixture();
        byte[] file = mvc.perform(as(f.dev, get(export(f.projectId))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(ReportController.XLSX))
                .andExpect(header().string("Content-Disposition", containsString(".xlsx")))
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            assertThat(ReportExcelWriterTest.numberOf(wb.getSheet(ReportExcelWriter.SHEET_OVERVIEW),
                    "Tổng số Test Case")).isEqualTo(6);
            assertThat(ReportExcelWriterTest.numberOf(wb.getSheet(ReportExcelWriter.SHEET_OVERVIEW),
                    "Tỷ lệ Pass trên số đã thực thi (%)")).isEqualTo(50.0);   // 2 Pass / 4 da chay
            assertThat(wb.getSheet(ReportExcelWriter.SHEET_TEST_CASES).getLastRowNum()).isEqualTo(6);
            assertThat(wb.getSheet(ReportExcelWriter.SHEET_BUGS).getLastRowNum()).isEqualTo(3);
            assertThat(wb.getSheet(ReportExcelWriter.SHEET_BUGS).getRow(1).getCell(0).getStringCellValue())
                    .isEqualTo("BUG-0001");
        }
    }

    // ------------------------------------------------------------ du lieu mau

    private record Fixture(long projectId, TestUser tester1, TestUser tester2, TestUser tester3, TestUser dev) {
    }

    private Fixture fixture() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester1 = newUser(Role.TESTER);
        TestUser tester2 = newUser(Role.TESTER);
        TestUser tester3 = newUser(Role.TESTER);
        TestUser dev = newUser(Role.DEVELOPER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester1);
        addMember(pm, projectId, tester2);
        addMember(pm, projectId, dev);

        long req1 = createRequirement(pm, projectId);
        long req2 = createRequirement(pm, projectId);
        long req3 = createRequirement(pm, projectId);
        createRequirement(pm, projectId);   // req4 chua co Test Case

        createTestCase(projectId, pm, TestStatus.PASS, tester1, req1);
        createTestCase(projectId, pm, TestStatus.PASS, tester1, req1);
        createTestCase(projectId, pm, TestStatus.FAIL, tester1, req2);
        createTestCase(projectId, pm, TestStatus.BLOCKED, tester3, null);
        createTestCase(projectId, pm, TestStatus.NOT_RUN, tester3, req3);
        createTestCase(projectId, pm, TestStatus.NOT_RUN, null, null);

        createBug(tester1, projectId, "Loi 1", "CRITICAL");
        createBug(tester1, projectId, "Loi 2", "CRITICAL");
        createBug(tester1, projectId, "Loi 3", "MINOR");
        return new Fixture(projectId, tester1, tester2, tester3, dev);
    }

    private long createRequirement(TestUser who, long projectId) throws Exception {
        String body = mvc.perform(as(who, withJson(post(ApiPaths.REQUIREMENTS.replace("{projectId}",
                        String.valueOf(projectId))), toJson(Map.of("title", "Yêu cầu", "content", "Noi dung")))))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    private static String member(TestUser u) {
        return "$.memberProgress[?(@.userId == " + u.id() + ")]";
    }

    private static String dashboard(long projectId) {
        return ApiPaths.REPORTS.replace("{projectId}", String.valueOf(projectId)) + "/dashboard";
    }

    private static String export(long projectId) {
        return ApiPaths.REPORTS.replace("{projectId}", String.valueOf(projectId)) + "/export";
    }
}
