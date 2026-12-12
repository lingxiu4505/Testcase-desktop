package com.tcm.backend.testrun;

import com.tcm.backend.testcase.TestCaseTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.6 - Test Run: tao dot, nhap ket qua, anh minh chung, lich su, trang thai dot, quyen. */
@TestPropertySource(properties = "tcm.storage.root-dir=target/test-attachments")
class TestRunIntegrationTest extends TestCaseTestSupport {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    @Test
    void luongThucThiDayDu() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long tc1 = createTestCase(pm, projectId, "Đăng nhập", Map.of());
        long tc2 = createTestCase(pm, projectId, "Đăng xuất", Map.of());

        long runId = createRun(tester, projectId, "Sprint 1", List.of(tc1, tc2, tc1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.testCaseIds", contains((int) tc1, (int) tc2)))
                .andReturnId();
        mvc.perform(as(tester, get(testRuns(projectId))))
                .andExpect(jsonPath("$[0].id").value(runId))
                .andExpect(jsonPath("$[0].testCaseIds", hasSize(2)));

        long r1 = resultIdOf(tester, projectId, runId, tc1);
        // lan dau: ghi vao dong co san, dot tu chuyen IN_PROGRESS, Test Case cap nhat trang thai
        record(tester, projectId, r1, "PASS", "Vao trang chu")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(r1))
                .andExpect(jsonPath("$.testerId").value(tester.id()))
                .andExpect(jsonPath("$.executedAt").isNotEmpty());
        mvc.perform(as(tester, get(testRuns(projectId) + "/" + runId)))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.startDate").isNotEmpty());

        // thuc thi lai -> dong moi, dong cu giu nguyen
        long r1b = readJson(record(tester, projectId, r1, "FAIL", "Loi 500")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).get("id").asLong();
        assertThat(r1b).isNotEqualTo(r1);
        mvc.perform(as(tester, get(testCases(projectId) + "/" + tc1)))
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.actualResult").value("Loi 500"));

        // anh minh chung gan voi lan thuc thi moi
        long attachmentId = Long.parseLong(upload(tester, r1b, "loi.png", "image/png", PNG)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(as(tester, get(testRuns(projectId) + "/" + runId + "/results")))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.testCaseId == " + tc1 + ")].id", contains((int) r1b)))
                .andExpect(jsonPath("$[?(@.testCaseId == " + tc1 + ")].status", contains("FAIL")))
                .andExpect(jsonPath("$[?(@.testCaseId == " + tc1 + ")].attachmentIds[0]", contains((int) attachmentId)))
                .andExpect(jsonPath("$[?(@.testCaseId == " + tc2 + ")].status", contains("NOT_RUN")));
        byte[] image = mvc.perform(as(tester, get(ApiPaths.ATTACHMENTS + "/" + attachmentId)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(image).isEqualTo(PNG);

        // lich su: moi nhat truoc
        mvc.perform(as(tester, get(testCases(projectId) + "/" + tc1 + "/history")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", contains("FAIL", "PASS")))
                .andExpect(jsonPath("$[*].id", contains((int) r1b, (int) r1)));
        mvc.perform(as(tester, get(testCases(projectId) + "/" + tc2 + "/history")))
                .andExpect(jsonPath("$", hasSize(0)));

        // hoan thanh dot -> khong nhap them, khong quay lui
        changeStatus(tester, projectId, runId, "COMPLETED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endDate").isNotEmpty());
        record(tester, projectId, resultIdOf(tester, projectId, runId, tc2), "PASS", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RUN_COMPLETED"));
        changeStatus(tester, projectId, runId, "IN_PROGRESS")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void doiTrangThai_khongNhayCoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        long tc = createTestCase(pm, projectId, "A", Map.of());
        long runId = createRun(pm, projectId, "R", List.of(tc)).andReturnId();

        changeStatus(pm, projectId, runId, "COMPLETED").andExpect(status().isBadRequest());
        changeStatus(pm, projectId, runId, "IN_PROGRESS").andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        changeStatus(pm, projectId, runId, "COMPLETED").andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void taoDot_duLieuKhongHopLe() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        long otherProject = createProject(pm);
        long foreignTc = createTestCase(pm, otherProject, "Ngoai", Map.of());

        createRun(pm, projectId, "Rong", List.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NO_TEST_CASE"));
        createRun(pm, projectId, " ", List.of(foreignTc)).andExpect(status().isBadRequest());
        createRun(pm, projectId, "Sai du an", List.of(foreignTc)).andExpect(status().isNotFound());
        mvc.perform(as(pm, get(testRuns(projectId)))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ketQuaThieuTrangThaiHoacFailKhongMoTa_tra400() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        long tc = createTestCase(pm, projectId, "A", Map.of());
        long runId = createRun(pm, projectId, "R", List.of(tc)).andReturnId();
        long resultId = resultIdOf(pm, projectId, runId, tc);

        record(pm, projectId, resultId, null, "x").andExpect(status().isBadRequest());
        record(pm, projectId, resultId, "FAIL", " ").andExpect(status().isBadRequest());
        record(pm, projectId, resultId, "BLOCKED", null).andExpect(status().isOk());
    }

    @Test
    void quyen_nguoiNgoaiVaDeveloper() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser dev = newUser(Role.DEVELOPER);
        TestUser tester = newUser(Role.TESTER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, dev);
        addMember(pm, projectId, tester);
        long tc = createTestCase(pm, projectId, "A", Map.of());
        long runId = createRun(pm, projectId, "R", List.of(tc)).andReturnId();
        long resultId = resultIdOf(pm, projectId, runId, tc);

        mvc.perform(as(outsider, get(testRuns(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(testRuns(projectId) + "/" + runId + "/results"))).andExpect(status().isForbidden());
        record(outsider, projectId, resultId, "PASS", null).andExpect(status().isForbidden());
        upload(outsider, resultId, "a.png", "image/png", PNG).andExpect(status().isForbidden());
        // ket qua cua du an nay khong sua duoc qua URL du an khac
        long foreignProject = createProject(newUser(Role.PROJECT_MANAGER));
        record(pm, foreignProject, resultId, "PASS", null).andExpect(status().isForbidden());
        long ownOtherProject = createProject(pm);
        record(pm, ownOtherProject, resultId, "PASS", null).andExpect(status().isNotFound());

        // Developer xem duoc nhung khong nhap ket qua / tao dot
        mvc.perform(as(dev, get(testRuns(projectId) + "/" + runId + "/results"))).andExpect(status().isOk());
        record(dev, projectId, resultId, "PASS", null).andExpect(status().isForbidden());
        createRun(dev, projectId, "R2", List.of(tc)).andExpect(status().isForbidden());

        // xoa dot: chi PM/Admin
        mvc.perform(as(tester, delete(testRuns(projectId) + "/" + runId))).andExpect(status().isForbidden());
        mvc.perform(as(pm, delete(testRuns(projectId) + "/" + runId))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(testRuns(projectId) + "/" + runId))).andExpect(status().isNotFound());
    }

    @Test
    void anhMinhChung_chiNhanAnhThat_vaNguoiNgoaiKhongTaiVeDuoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        long tc = createTestCase(pm, projectId, "A", Map.of());
        long runId = createRun(pm, projectId, "R", List.of(tc)).andReturnId();
        long resultId = resultIdOf(pm, projectId, runId, tc);

        upload(pm, resultId, "a.txt", "text/plain", "abc".getBytes())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE"));
        upload(pm, 987654321L, "a.png", "image/png", PNG).andExpect(status().isNotFound());

        long id = Long.parseLong(upload(pm, resultId, "..\\..\\a:b.png", "image/png", PNG)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(as(outsider, get(ApiPaths.ATTACHMENTS + "/" + id))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, delete(ApiPaths.ATTACHMENTS + "/" + id))).andExpect(status().isForbidden());
        mvc.perform(as(pm, delete(ApiPaths.ATTACHMENTS + "/" + id))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(ApiPaths.ATTACHMENTS + "/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void anhCuaBug_kiemTraQuyenTheoDuAnCuaBug() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        long tc = createTestCase(pm, projectId, "A", Map.of());
        long runId = createRun(pm, projectId, "R", List.of(tc)).andReturnId();
        long resultId = resultIdOf(pm, projectId, runId, tc);
        record(pm, projectId, resultId, "FAIL", "Loi 500").andExpect(status().isOk());

        // Bug tao tu ket qua Fail qua API Bug (TV4)
        Map<String, Object> bug = new HashMap<>();
        bug.put("title", "Loi dang nhap");
        bug.put("severity", "MAJOR");
        bug.put("priority", "HIGH");
        bug.put("testResultId", resultId);
        long bugId = readJson(mvc.perform(as(pm, withJson(post(path(ApiPaths.BUGS, projectId)), toJson(bug))))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).get("id").asLong();

        mvc.perform(as(outsider, multipart(ApiPaths.ATTACHMENTS)
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("ownerType", "BUG").param("ownerId", String.valueOf(bugId))))
                .andExpect(status().isForbidden());
        long id = Long.parseLong(mvc.perform(as(pm, multipart(ApiPaths.ATTACHMENTS)
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("ownerType", "BUG").param("ownerId", String.valueOf(bugId))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(as(outsider, get(ApiPaths.ATTACHMENTS + "/" + id))).andExpect(status().isForbidden());
        mvc.perform(as(pm, get(ApiPaths.ATTACHMENTS + "/" + id))).andExpect(status().isOk());
        // duong upload rieng cua Bug (BugService -> FileStorageService.store) van hoat dong
        mvc.perform(as(pm, multipart(path(ApiPaths.BUGS, projectId) + "/" + bugId + "/attachments")
                        .file(new MockMultipartFile("file", "b.png", "image/png", PNG))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentIds", hasSize(2)));
    }

    // ------------------------------------------------------------ tien ich

    private RunResult createRun(TestUser user, long projectId, String name, List<Long> caseIds) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("testCaseIds", caseIds);
        return new RunResult(mvc.perform(as(user, withJson(post(testRuns(projectId)), toJson(body)))));
    }

    private ResultActions record(TestUser user, long projectId, long resultId, String status, String actual)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        body.put("actualResult", actual);
        return mvc.perform(as(user, withJson(put(testRuns(projectId) + "/results/" + resultId), toJson(body))));
    }

    private ResultActions changeStatus(TestUser user, long projectId, long runId, String value) throws Exception {
        return mvc.perform(as(user, patch(testRuns(projectId) + "/" + runId + "/status").param("value", value)));
    }

    private ResultActions upload(TestUser user, long resultId, String fileName, String contentType, byte[] content)
            throws Exception {
        return mvc.perform(as(user, multipart(ApiPaths.ATTACHMENTS)
                .file(new MockMultipartFile("file", fileName, contentType, content))
                .param("ownerType", "TEST_RESULT")
                .param("ownerId", String.valueOf(resultId))));
    }

    private long resultIdOf(TestUser user, long projectId, long runId, long testCaseId) throws Exception {
        String body = mvc.perform(as(user, get(testRuns(projectId) + "/" + runId + "/results")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        for (var node : readJson(body)) {
            if (node.get("testCaseId").asLong() == testCaseId) {
                return node.get("id").asLong();
            }
        }
        throw new AssertionError("Khong thay ket qua cua Test Case " + testCaseId);
    }

    /** Boc ResultActions de lay id dot vua tao gon hon. */
    private final class RunResult implements ResultActions {
        private final ResultActions delegate;

        RunResult(ResultActions delegate) {
            this.delegate = delegate;
        }

        long andReturnId() throws Exception {
            return readJson(delegate.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
                    .get("id").asLong();
        }

        @Override
        public RunResult andExpect(org.springframework.test.web.servlet.ResultMatcher matcher) throws Exception {
            delegate.andExpect(matcher);
            return this;
        }

        @Override
        public ResultActions andDo(org.springframework.test.web.servlet.ResultHandler handler) throws Exception {
            return delegate.andDo(handler);
        }

        @Override
        public org.springframework.test.web.servlet.MvcResult andReturn() {
            return delegate.andReturn();
        }
    }
}
