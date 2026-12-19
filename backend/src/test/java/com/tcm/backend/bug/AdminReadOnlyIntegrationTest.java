package com.tcm.backend.bug;

import com.tcm.backend.storage.Attachment;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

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
 * Admin la quan tri he thong: chi xem Test Run, ket qua thuc thi, Bug; khong thuc thi kiem thu,
 * khong tao/sua/phan cong/chuyen trang thai Bug, khong tai minh chung. PM/Tester van lam duoc.
 */
class AdminReadOnlyIntegrationTest extends Tv4TestSupport {

    private TestUser pm;
    private TestUser tester;
    private TestUser dev;
    private TestUser admin;
    private long projectId;
    private long testCaseId;
    private String runs;

    @BeforeEach
    void setUp() throws Exception {
        pm = newUser(Role.PROJECT_MANAGER);
        tester = newUser(Role.TESTER);
        dev = newUser(Role.DEVELOPER);
        admin = admin();
        projectId = createProject(pm);
        addMember(pm, projectId, tester);
        addMember(pm, projectId, dev);
        testCaseId = createTestCase(projectId, pm, TestStatus.NOT_RUN, tester, null);
        runs = ApiPaths.TEST_RUNS.replace("{projectId}", String.valueOf(projectId));
    }

    @Test
    void admin_chiXemTestRun_khongTaoChayGhiKetQuaXoa() throws Exception {
        String created = mvc.perform(as(tester, withJson(post(runs), runJson("Sprint 1"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long runId = readJson(created).get("id").asLong();
        String results = mvc.perform(as(admin, get(runs + "/" + runId + "/results")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long resultId = readJson(results).get(0).get("id").asLong();

        mvc.perform(as(admin, get(runs))).andExpect(status().isOk());
        mvc.perform(as(admin, get(runs + "/" + runId))).andExpect(status().isOk());

        mvc.perform(as(admin, withJson(post(runs), runJson("Admin tạo"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TESTCASE_FORBIDDEN"));
        mvc.perform(as(admin, patch(runs + "/" + runId + "/status").param("value", "IN_PROGRESS")))
                .andExpect(status().isForbidden());
        mvc.perform(as(admin, withJson(put(runs + "/results/" + resultId),
                        toJson(Map.of("status", "PASS", "actualResult", "OK")))))
                .andExpect(status().isForbidden());
        mvc.perform(as(admin, multipart(ApiPaths.ATTACHMENTS).file(png())
                        .param("ownerType", Attachment.OwnerType.TEST_RESULT.name())
                        .param("ownerId", String.valueOf(resultId))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_FORBIDDEN"));
        mvc.perform(as(admin, delete(runs + "/" + runId))).andExpect(status().isForbidden());

        // Tester tai minh chung; Admin khong xoa duoc
        String attachment = mvc.perform(as(tester, multipart(ApiPaths.ATTACHMENTS).file(png())
                        .param("ownerType", Attachment.OwnerType.TEST_RESULT.name())
                        .param("ownerId", String.valueOf(resultId))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(as(admin, delete(ApiPaths.ATTACHMENTS + "/" + attachment)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_FORBIDDEN"));

        // Tester van chay va ghi ket qua; chi PM xoa Test Run
        mvc.perform(as(tester, patch(runs + "/" + runId + "/status").param("value", "IN_PROGRESS")))
                .andExpect(status().isOk());
        mvc.perform(as(tester, withJson(put(runs + "/results/" + resultId),
                        toJson(Map.of("status", "PASS", "actualResult", "OK")))))
                .andExpect(status().isOk());
        mvc.perform(as(tester, delete(runs + "/" + runId))).andExpect(status().isForbidden());
        mvc.perform(as(pm, delete(runs + "/" + runId))).andExpect(status().isNoContent());
    }

    @Test
    void admin_chiXemBug_khongTaoSuaPhanCongChuyenTrangThaiDinhKem() throws Exception {
        long bugId = createBug(tester, projectId, "Ứng dụng bị treo", "MAJOR");

        mvc.perform(as(admin, get(bugs(projectId)))).andExpect(status().isOk());
        mvc.perform(as(admin, get(bugs(projectId) + "/" + bugId))).andExpect(status().isOk());
        mvc.perform(as(admin, get(bugs(projectId) + "/" + bugId + "/history"))).andExpect(status().isOk());

        mvc.perform(as(admin, withJson(post(bugs(projectId)), toJson(Map.of("title", "Admin báo lỗi")))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BUG_FORBIDDEN"));
        mvc.perform(as(admin, withJson(put(bugs(projectId) + "/" + bugId), toJson(Map.of("title", "Admin sửa")))))
                .andExpect(status().isForbidden());
        assign(admin, projectId, bugId, dev).andExpect(status().isForbidden());
        mvc.perform(as(admin, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(png())))
                .andExpect(status().isForbidden());

        // Tester phan cong, Developer sua, Admin khong duoc dong/mo lai
        assign(tester, projectId, bugId, dev).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.FIXED).andExpect(status().isOk());
        move(admin, projectId, bugId, BugStatus.RETEST).andExpect(status().isForbidden());
        move(tester, projectId, bugId, BugStatus.RETEST).andExpect(status().isOk());
        move(admin, projectId, bugId, BugStatus.CLOSED).andExpect(status().isForbidden());
        move(admin, projectId, bugId, BugStatus.REOPENED).andExpect(status().isForbidden());
        move(pm, projectId, bugId, BugStatus.CLOSED).andExpect(status().isOk());

        mvc.perform(as(pm, get(bugs(projectId) + "/" + bugId)))
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.title").value("Ứng dụng bị treo"));
    }

    private String runJson(String name) throws Exception {
        return toJson(Map.of("name", name, "testCaseIds", List.of(testCaseId)));
    }

    private static MockMultipartFile png() {
        // PNG toi thieu: chu ky 8 byte
        return new MockMultipartFile("file", "a.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
    }
}
