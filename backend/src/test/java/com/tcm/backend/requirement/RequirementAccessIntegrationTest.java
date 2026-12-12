package com.tcm.backend.requirement;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API Yeu cau va AI chi danh cho thanh vien du an hoac Admin. */
class RequirementAccessIntegrationTest extends ApiTestSupport {

    @Test
    void nguoiNgoaiDuAn_khongTruyCapDuocYeuCauVaAi() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        String reqs = ApiPaths.REQUIREMENTS.replace("{projectId}", String.valueOf(projectId));
        String ai = ApiPaths.AI_GENERATION.replace("{projectId}", String.valueOf(projectId));

        String created = mvc.perform(as(pm, withJson(post(reqs),
                        toJson(Map.of("title", "Đăng nhập", "content", "Mat khau 8-20 ky tu")))))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long reqId = readJson(created).get("id").asLong();

        mvc.perform(as(outsider, get(reqs))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(reqs + "/" + reqId))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, withJson(post(reqs), toJson(Map.of("title", "X", "content", "Y")))))
                .andExpect(status().isForbidden());
        mvc.perform(as(outsider, withJson(put(reqs + "/" + reqId), toJson(Map.of("title", "X", "content", "Y")))))
                .andExpect(status().isForbidden());
        mvc.perform(as(outsider, delete(reqs + "/" + reqId))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, withJson(post(ai + "/generate"),
                        toJson(Map.of("requirementId", reqId, "techniques", List.of("EQUIVALENCE_PARTITIONING"))))))
                .andExpect(status().isForbidden());
        mvc.perform(as(outsider, withJson(post(ai + "/approve"), "[]"))).andExpect(status().isForbidden());

        // Thanh vien va Admin van dung duoc
        mvc.perform(as(pm, get(reqs))).andExpect(status().isOk());
        mvc.perform(as(admin(), get(reqs))).andExpect(status().isOk());
    }

    private long createProject(TestUser owner) throws Exception {
        String body = mvc.perform(as(owner, withJson(post(ApiPaths.PROJECTS),
                        toJson(Map.of("code", unique("R"), "name", "Du an quyen yeu cau")))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }
}
