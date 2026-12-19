package com.tcm.backend.testcase;

import com.fasterxml.jackson.databind.JsonNode;
import com.tcm.common.enums.Role;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.5 - Test Case: CRUD, sinh ma, tim kiem/loc, phan cong, quyen, import/export Excel. */
class TestCaseIntegrationTest extends TestCaseTestSupport {

    // ------------------------------------------------------------ CRUD + ma

    @Test
    void themSuaXoa_vaGanModuleYeuCau() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        long moduleId = createModule(pm, projectId, "Đăng nhập", null);
        long reqId = createRequirement(pm, projectId, "REQ-01");

        String body = mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson("Dang nhap dung",
                        Map.of("moduleId", moduleId, "requirementId", reqId, "priority", "HIGH")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("TC-0001"))
                .andExpect(jsonPath("$.moduleId").value(moduleId))
                .andExpect(jsonPath("$.requirementCode").value("REQ-01"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.status").value("NOT_RUN"))
                .andExpect(jsonPath("$.origin").value("MANUAL"))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long id = readJson(body).get("id").asLong();

        mvc.perform(as(pm, withJson(put(testCases(projectId) + "/" + id), testCaseJson("Dang nhap - sua",
                        Map.of("code", "TC-LOGIN", "priority", "LOW")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TC-LOGIN"))
                .andExpect(jsonPath("$.name").value("Dang nhap - sua"))
                .andExpect(jsonPath("$.moduleId").isEmpty())
                .andExpect(jsonPath("$.requirementId").isEmpty())
                .andExpect(jsonPath("$.priority").value("LOW"));

        mvc.perform(as(pm, get(testCases(projectId) + "/" + id))).andExpect(status().isOk());
        mvc.perform(as(pm, delete(testCases(projectId) + "/" + id))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(testCases(projectId) + "/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void maTuSinh_khongCapLaiSauKhiXoa_vaBoQuaMaDaDung() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        createTestCase(pm, projectId, "A", Map.of());
        createTestCase(pm, projectId, "B", Map.of());
        long third = createTestCase(pm, projectId, "C", Map.of());
        mvc.perform(as(pm, delete(testCases(projectId) + "/" + third))).andExpect(status().isNoContent());
        createTestCase(pm, projectId, "Ma tu nhap", Map.of("code", "TC-0005"));

        mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson("D", Map.of()))))
                .andExpect(jsonPath("$.code").value("TC-0004"));
        mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson("E", Map.of()))))
                .andExpect(jsonPath("$.code").value("TC-0006"));
        // trung ma tu nhap -> 409
        mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson("F", Map.of("code", "TC-0001")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CODE"));
    }

    @Test
    void taoDongThoi_khongTrungMa() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<String>> jobs = new ArrayList<>();
            for (int i = 0; i < 18; i++) {
                String name = "Song song " + i;
                jobs.add(() -> {
                    String body = mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson(name, Map.of()))))
                            .andExpect(status().isCreated())
                            .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
                    return readJson(body).get("code").asText();
                });
            }
            Set<String> codes = new HashSet<>();
            for (Future<String> f : pool.invokeAll(jobs)) {
                codes.add(f.get());
            }
            assertThat(codes).hasSize(18).contains("TC-0001", "TC-0018");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void duLieuKhongHopLe_tra400() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson(" ", Map.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Tên Test Case")));
        mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson("X", Map.of("steps", "")))))
                .andExpect(status().isBadRequest());
        // module cua du an khac
        long otherProject = createProject(pm);
        long foreignModule = createModule(pm, otherProject, "M", null);
        mvc.perform(as(pm, withJson(post(testCases(projectId)), testCaseJson("X", Map.of("moduleId", foreignModule)))))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ tim kiem / loc

    @Test
    void timKiemVaLoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long parent = createModule(pm, projectId, "Tài khoản", null);
        long child = createModule(pm, projectId, "Đăng nhập", parent);
        long other = createModule(pm, projectId, "Bao cao", null);
        long req = createRequirement(pm, projectId, "REQ-X");

        long a = createTestCase(pm, projectId, "Dang nhap 50% thanh cong", Map.of("moduleId", child, "priority", "HIGH",
                "requirementId", req));
        long b = createTestCase(pm, projectId, "Đổi mật khẩu", Map.of("moduleId", parent));
        createTestCase(pm, projectId, "Xuat bao cao", Map.of("moduleId", other, "priority", "HIGH"));
        assign(pm, projectId, List.of(a, b), tester.id()).andExpect(status().isOk());

        String url = testCases(projectId);
        mvc.perform(as(tester, get(url).param("keyword", "DANG NHAP")))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder((int) a)));
        mvc.perform(as(tester, get(url).param("keyword", "50%")))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(as(tester, get(url).param("keyword", "tc-000")))
                .andExpect(jsonPath("$", hasSize(3)));
        // loc module cha gom ca module con
        mvc.perform(as(tester, get(url).param("moduleId", String.valueOf(parent))))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder((int) a, (int) b)));
        mvc.perform(as(tester, get(url).param("priority", "HIGH").param("moduleId", String.valueOf(parent))))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder((int) a)));
        mvc.perform(as(tester, get(url).param("assigneeId", String.valueOf(tester.id()))))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(as(tester, get(url).param("unassigned", "true")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Xuat bao cao"));
        mvc.perform(as(tester, get(url).param("requirementId", String.valueOf(req))))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder((int) a)));
        mvc.perform(as(tester, get(url).param("status", "NOT_RUN")))
                .andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(as(tester, get(url).param("status", "PASS")))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // ------------------------------------------------------------ phan cong + quyen

    @Test
    void phanCong_chiPMAdmin_vaNguoiNhanPhaiLaThanhVienKhongPhaiDeveloper() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        TestUser dev = newUser(Role.DEVELOPER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        addMember(pm, projectId, dev);
        long tc = createTestCase(pm, projectId, "A", Map.of());

        assign(pm, projectId, List.of(tc), tester.id())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").value(tester.id()));
        assign(tester, projectId, List.of(tc), tester.id()).andExpect(status().isForbidden());
        assign(pm, projectId, List.of(tc), outsider.id())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_MEMBER"));
        assign(pm, projectId, List.of(tc), dev.id())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_TESTER"));
        assign(pm, projectId, List.of(tc, 987654321L), tester.id()).andExpect(status().isNotFound());
        // bo phan cong
        assign(pm, projectId, List.of(tc), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").isEmpty());
    }

    @Test
    void testerTuNhanVaTraLaiTestCase_pmThayNguoiPhuTrach() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser chi = newUser(Role.TESTER);
        TestUser an = newUser(Role.TESTER);
        TestUser dev = newUser(Role.DEVELOPER);
        long projectId = createProject(pm);
        addMember(pm, projectId, chi);
        addMember(pm, projectId, an);
        addMember(pm, projectId, dev);
        long tc1 = createTestCase(pm, projectId, "A", Map.of());
        long tc2 = createTestCase(pm, projectId, "B", Map.of());

        // chi nhan 2 TC chua ai phu trach -> PM thay ten chi o nguoi phu trach va loc duoc theo chi
        claim(chi, projectId, "claim", List.of(tc1, tc2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").value(chi.id()))
                .andExpect(jsonPath("$[1].assigneeId").value(chi.id()));
        mvc.perform(as(pm, get(testCases(projectId)).param("assigneeId", String.valueOf(chi.id()))))
                .andExpect(jsonPath("$", hasSize(2)));
        // nhan lai TC da la cua minh: khong loi
        claim(chi, projectId, "claim", List.of(tc1)).andExpect(status().isOk());

        // an khong lay duoc TC dang cua chi, ca lo bi tu choi (khong nhan TC nao)
        claim(an, projectId, "claim", List.of(tc1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_CASE_TAKEN"));
        // an khong tra lai TC cua chi duoc
        claim(an, projectId, "release", List.of(tc2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_YOUR_TEST_CASE"));
        // Developer va Admin chi xem: khong nhan / tra lai Test Case
        claim(dev, projectId, "claim", List.of(tc1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TESTCASE_FORBIDDEN"));
        claim(admin(), projectId, "release", List.of(tc1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TESTCASE_FORBIDDEN"));

        // chi tra lai tc2 -> an nhan duoc
        claim(chi, projectId, "release", List.of(tc2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").isEmpty());
        claim(an, projectId, "claim", List.of(tc2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").value(an.id()));

        // PM van doi nguoi phu trach duoc nhu cu
        assign(pm, projectId, List.of(tc1), an.id()).andExpect(status().isOk());
        claim(chi, projectId, "claim", List.of()).andExpect(status().isBadRequest());
    }

    @Test
    void quyenTheoDuAn_vaDeveloperChiXem() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser dev = newUser(Role.DEVELOPER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, dev);
        long tc = createTestCase(pm, projectId, "A", Map.of());

        mvc.perform(as(outsider, get(testCases(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, withJson(post(testCases(projectId)), testCaseJson("X", Map.of()))))
                .andExpect(status().isForbidden());
        mvc.perform(as(outsider, delete(testCases(projectId) + "/" + tc))).andExpect(status().isForbidden());

        mvc.perform(as(dev, get(testCases(projectId)))).andExpect(status().isOk());
        mvc.perform(as(dev, withJson(post(testCases(projectId)), testCaseJson("X", Map.of()))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TESTCASE_FORBIDDEN"));

        // Test Case cua du an khac khong truy cap duoc qua URL du an nay
        long otherProject = createProject(pm);
        mvc.perform(as(pm, get(testCases(otherProject) + "/" + tc))).andExpect(status().isNotFound());
        mvc.perform(as(pm, delete(testCases(otherProject) + "/" + tc))).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ Excel

    @Test
    void importExcel_mapMaYeuCau_vaExportLai() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        long reqId = createRequirement(pm, projectId, "REQ-001");
        createTestCase(pm, projectId, "Co san", Map.of());   // TC-0001

        byte[] file = workbook(
                new String[]{"Test Case ID", "Test Case Name", "Requirement ID", "Test Steps", "Expected Result", "Priority"},
                new String[]{"", "Import 1", "req-001", "Buoc 1", "OK", "high"},
                new String[]{"TC-IMP", "Import 2", "", "Buoc 2", "OK", ""});

        mvc.perform(as(pm, multipart(testCases(projectId) + "/import").file(xlsx(file))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("TC-0002"))
                .andExpect(jsonPath("$[0].requirementId").value(reqId))
                .andExpect(jsonPath("$[0].priority").value("HIGH"))
                .andExpect(jsonPath("$[0].origin").value("IMPORTED"))
                .andExpect(jsonPath("$[1].code").value("TC-IMP"))
                .andExpect(jsonPath("$[1].priority").value("MEDIUM"));

        byte[] exported = mvc.perform(as(pm, get(testCases(projectId) + "/export").param("keyword", "import")))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Disposition", containsString("testcases.xlsx")))
                .andReturn().getResponse().getContentAsByteArray();
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(exported))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(2);
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("TC-0002");
            assertThat(sheet.getRow(1).getCell(2).getStringCellValue()).isEqualTo("REQ-001");
        }
    }

    @Test
    void importExcel_coDongLoi_khongLuuGi_vaBaoTungDong() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        createTestCase(pm, projectId, "Co san", Map.of());   // TC-0001

        byte[] file = workbook(
                new String[]{"Test Case ID", "Test Case Name", "Requirement ID", "Test Steps", "Expected Result"},
                new String[]{"", "Hợp lệ", "", "Buoc", "OK"},
                new String[]{"", "Sai yeu cau", "REQ-KHONG-CO", "Buoc", "OK"},
                new String[]{"TC-0001", "Trung ma", "", "Buoc", "OK"},
                new String[]{"", "Thieu buoc", "", "", "OK"});

        String body = mvc.perform(as(pm, multipart(testCases(projectId) + "/import").file(xlsx(file))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IMPORT_INVALID_ROWS"))
                .andExpect(jsonPath("$.details", hasSize(3)))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        JsonNode details = readJson(body).get("details");
        assertThat(details.get(0).asText()).startsWith("Dòng 3:").contains("REQ-KHONG-CO");
        assertThat(details.get(1).asText()).startsWith("Dòng 4:").contains("TC-0001");
        assertThat(details.get(2).asText()).startsWith("Dòng 5:").contains("Test Steps");

        mvc.perform(as(pm, get(testCases(projectId)))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void importFileHong_tra400() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        mvc.perform(as(pm, multipart(testCases(projectId) + "/import").file(xlsx("abc".getBytes()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IMPORT_FAILED"));
    }

    // ------------------------------------------------------------ tien ich

    private org.springframework.test.web.servlet.ResultActions assign(TestUser user, long projectId, List<Long> ids,
                                                                      Long assigneeId) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("testCaseIds", ids);
        body.put("assigneeId", assigneeId);
        return mvc.perform(as(user, withJson(patch(testCases(projectId) + "/assign"), toJson(body))));
    }

    /** action = "claim" (nhan) hoac "release" (tra lai). */
    private org.springframework.test.web.servlet.ResultActions claim(TestUser user, long projectId, String action,
                                                                     List<Long> ids) throws Exception {
        return mvc.perform(as(user, withJson(patch(testCases(projectId) + "/" + action), toJson(ids))));
    }

    private static MockMultipartFile xlsx(byte[] content) {
        return new MockMultipartFile("file", "testcases.xlsx", TestCaseController.XLSX, content);
    }

    private static byte[] workbook(String[]... rows) throws Exception {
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
