package com.tcm.backend.testcase;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Duyet ban nhap AI (NFR08): Test Case vua luu tu dong giao cho nguoi sinh / duyet. */
class AiApproveAssigneeIntegrationTest extends TestCaseTestSupport {

    @Test
    void testerDuyet_testCaseGiaoChoChinhTester() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);

        mvc.perform(as(tester, withJson(post(approve(projectId)), drafts("Điểm 69", "Điểm 70"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].origin").value("AI_GENERATED"))
                .andExpect(jsonPath("$[0].reviewStatus").value("APPROVED"))
                .andExpect(jsonPath("$[0].assigneeId").value(tester.id()))
                .andExpect(jsonPath("$[1].assigneeId").value(tester.id()));

        // danh sach "Test Case cua toi" co ngay 2 Test Case vua duyet
        mvc.perform(as(tester, get(testCases(projectId) + "?assigneeId=" + tester.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void pmDuyet_testCaseGiaoChoPm_vaVanPhanCongLaiDuoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);

        String body = mvc.perform(as(pm, withJson(post(approve(projectId)), drafts("Điểm âm"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").value(pm.id()))
                .andReturn().getResponse().getContentAsString();
        long tc = readJson(body).get(0).get("id").asLong();

        mvc.perform(as(pm, withJson(patch(testCases(projectId) + "/assign"),
                        toJson(Map.of("testCaseIds", List.of(tc), "assigneeId", tester.id())))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId").value(tester.id()));
    }

    private static String approve(long projectId) {
        return path(ApiPaths.AI_GENERATION, projectId) + "/approve";
    }

    private String drafts(String... names) throws Exception {
        StringBuilder json = new StringBuilder("[");
        for (String name : names) {
            json.append(json.length() > 1 ? "," : "").append(testCaseJson(name, Map.of()));
        }
        return json.append("]").toString();
    }
}
