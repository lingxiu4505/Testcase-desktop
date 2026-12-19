package com.tcm.backend.testcase;

import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SRS 3.5 - Admin quan tri he thong, chi xem Test Case; them/sua/xoa/import: PM, Tester;
 * phan cong: chi PM.
 */
class TestCaseRoleIntegrationTest extends TestCaseTestSupport {

    @Test
    void admin_chiXemTestCase_khongThemSuaXoaImportPhanCong() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long tc = createTestCase(pm, projectId, "Đăng nhập đúng", Map.of());
        TestUser admin = admin();

        mvc.perform(as(admin, get(testCases(projectId)))).andExpect(status().isOk());
        mvc.perform(as(admin, get(testCases(projectId) + "/" + tc)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Đăng nhập đúng"));
        mvc.perform(as(admin, get(testCases(projectId) + "/export"))).andExpect(status().isOk());

        mvc.perform(as(admin, withJson(post(testCases(projectId)), testCaseJson("Admin thêm", Map.of()))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TESTCASE_FORBIDDEN"));
        mvc.perform(as(admin, withJson(put(testCases(projectId) + "/" + tc), testCaseJson("Admin sửa", Map.of()))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TESTCASE_FORBIDDEN"));
        mvc.perform(as(admin, delete(testCases(projectId) + "/" + tc)))
                .andExpect(status().isForbidden());
        mvc.perform(as(admin, multipart(testCases(projectId) + "/import")
                        .file(new MockMultipartFile("file", "tc.xlsx", "application/octet-stream", new byte[]{1, 2}))))
                .andExpect(status().isForbidden());
        mvc.perform(as(admin, withJson(patch(testCases(projectId) + "/assign"), assignJson(tc, tester.id()))))
                .andExpect(status().isForbidden());

        // Test Case khong bi thay doi
        mvc.perform(as(pm, get(testCases(projectId) + "/" + tc)))
                .andExpect(jsonPath("$.name").value("Đăng nhập đúng"))
                .andExpect(jsonPath("$.assigneeId").isEmpty());
    }

    @Test
    void tester_suaDuocTestCase_nhungKhongPhanCong_pmPhanCongDuoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long tc = createTestCase(tester, projectId, "Tester tạo", Map.of());

        mvc.perform(as(tester, withJson(put(testCases(projectId) + "/" + tc), testCaseJson("Tester sửa", Map.of()))))
                .andExpect(status().isOk());
        mvc.perform(as(tester, withJson(patch(testCases(projectId) + "/assign"), assignJson(tc, tester.id()))))
                .andExpect(status().isForbidden());
        mvc.perform(as(pm, withJson(patch(testCases(projectId) + "/assign"), assignJson(tc, tester.id()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").value(tester.id()));
    }

    private String assignJson(long testCaseId, Long assigneeId) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("testCaseIds", List.of(testCaseId));
        body.put("assigneeId", assigneeId);
        return toJson(body);
    }
}
