package com.tcm.backend.requirement;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SRS 3.3 - phan quyen Yeu cau trong du an:
 * import/them/sua: PM, Tester; xoa: PM; Admin va Developer chi xem.
 * Sinh/duyet Test Case AI: PM, Tester.
 */
class RequirementRoleIntegrationTest extends ApiTestSupport {

    private TestUser pm;
    private TestUser memberPm;
    private TestUser tester;
    private TestUser developer;
    private String reqs;
    private String ai;

    @BeforeEach
    void setUp() throws Exception {
        pm = newUser(Role.PROJECT_MANAGER);
        memberPm = newUser(Role.PROJECT_MANAGER);
        tester = newUser(Role.TESTER);
        developer = newUser(Role.DEVELOPER);
        long projectId = createProject(pm);
        for (TestUser member : List.of(memberPm, tester, developer)) {
            mvc.perform(as(pm, post(ApiPaths.PROJECTS + "/" + projectId + "/members/" + member.id())))
                    .andExpect(status().is2xxSuccessful());
        }
        reqs = ApiPaths.REQUIREMENTS.replace("{projectId}", String.valueOf(projectId));
        ai = ApiPaths.AI_GENERATION.replace("{projectId}", String.valueOf(projectId));
    }

    @Test
    void developer_chiXem_khongImportThemSuaXoa() throws Exception {
        long id = createRequirement(pm);

        mvc.perform(as(developer, get(reqs))).andExpect(status().isOk());
        mvc.perform(as(developer, get(reqs + "/" + id))).andExpect(status().isOk());

        mvc.perform(as(developer, withJson(post(reqs), body("Của dev"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(as(developer, withJson(put(reqs + "/" + id), body("Dev sửa"))))
                .andExpect(status().isForbidden());
        mvc.perform(as(developer, multipart(reqs + "/extract").file(txtFile())))
                .andExpect(status().isForbidden());
        mvc.perform(as(developer, withJson(post(reqs + "/import"), importBody())))
                .andExpect(status().isForbidden());
        mvc.perform(as(developer, delete(reqs + "/" + id)))
                .andExpect(status().isForbidden());

        // yeu cau van con nguyen
        mvc.perform(as(pm, get(reqs + "/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Yêu cầu gốc"));
    }

    @Test
    void tester_importThemSuaDuoc_nhungKhongXoaDuoc() throws Exception {
        long id = createRequirement(tester);
        mvc.perform(as(tester, withJson(put(reqs + "/" + id), body("Tester sửa"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tester sửa"));
        mvc.perform(as(tester, multipart(reqs + "/extract").file(txtFile())))
                .andExpect(status().isOk());
        mvc.perform(as(tester, withJson(post(reqs + "/import"), importBody())))
                .andExpect(status().isOk());

        mvc.perform(as(tester, delete(reqs + "/" + id)))
                .andExpect(status().isForbidden());
        mvc.perform(as(tester, get(reqs + "/" + id))).andExpect(status().isOk());
    }

    @Test
    void pmThanhVien_vaChuDuAn_xoaDuoc() throws Exception {
        long byMemberPm = createRequirement(tester);
        mvc.perform(as(memberPm, delete(reqs + "/" + byMemberPm))).andExpect(status().is2xxSuccessful());
        mvc.perform(as(pm, get(reqs + "/" + byMemberPm))).andExpect(status().isNotFound());

        long byOwner = createRequirement(tester);
        mvc.perform(as(pm, delete(reqs + "/" + byOwner))).andExpect(status().is2xxSuccessful());
    }

    @Test
    void admin_chiXem_khongImportThemSuaXoa() throws Exception {
        TestUser admin = admin();
        long id = createRequirement(pm);

        mvc.perform(as(admin, get(reqs))).andExpect(status().isOk());
        mvc.perform(as(admin, get(reqs + "/" + id))).andExpect(status().isOk());

        mvc.perform(as(admin, withJson(post(reqs), body("Admin thêm")))).andExpect(status().isForbidden());
        mvc.perform(as(admin, withJson(put(reqs + "/" + id), body("Admin sửa")))).andExpect(status().isForbidden());
        mvc.perform(as(admin, multipart(reqs + "/extract").file(txtFile()))).andExpect(status().isForbidden());
        mvc.perform(as(admin, withJson(post(reqs + "/import"), importBody()))).andExpect(status().isForbidden());
        mvc.perform(as(admin, delete(reqs + "/" + id))).andExpect(status().isForbidden());

        mvc.perform(as(pm, get(reqs + "/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Yêu cầu gốc"));
    }

    @Test
    void sinhTestCaseAi_chiPmVaTester() throws Exception {
        long id = createRequirement(pm);
        String generate = toJson(Map.of("requirementId", id, "techniques", List.of("EQUIVALENCE_PARTITIONING")));
        for (TestUser user : List.of(admin(), developer)) {
            mvc.perform(as(user, withJson(post(ai + "/generate"), generate)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
            mvc.perform(as(user, withJson(post(ai + "/approve"), "[]")))
                    .andExpect(status().isForbidden());
        }
        // PM/Tester qua duoc kiem tra quyen (ket qua nghiep vu khong phai 403)
        for (TestUser user : List.of(pm, tester)) {
            mvc.perform(as(user, withJson(post(ai + "/approve"), "[]")))
                    .andExpect(result -> assertNotEquals(403, result.getResponse().getStatus()));
        }
    }

    @Test
    void pmKhongThuocDuAn_khongSuaXoaDuoc() throws Exception {
        TestUser otherPm = newUser(Role.PROJECT_MANAGER);
        long id = createRequirement(pm);
        mvc.perform(as(otherPm, withJson(put(reqs + "/" + id), body("Người ngoài sửa"))))
                .andExpect(status().isForbidden());
        mvc.perform(as(otherPm, delete(reqs + "/" + id))).andExpect(status().isForbidden());
    }

    private long createRequirement(TestUser user) throws Exception {
        String created = mvc.perform(as(user, withJson(post(reqs), body("Yêu cầu gốc"))))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return readJson(created).get("id").asLong();
    }

    private String body(String title) throws Exception {
        return toJson(Map.of("title", title, "content", "Mật khẩu 8-20 ký tự"));
    }

    private String importBody() throws Exception {
        return toJson(Map.of("source", "TXT", "sourceFile", "srs.txt",
                "requirements", List.of(Map.of("title", "Import 1", "content", "Nội dung 1"))));
    }

    private static MockMultipartFile txtFile() {
        return new MockMultipartFile("file", "srs.txt", "text/plain",
                "1. Đăng nhập\nNgười dùng đăng nhập bằng tên và mật khẩu.".getBytes(StandardCharsets.UTF_8));
    }

    private long createProject(TestUser owner) throws Exception {
        String body = mvc.perform(as(owner, withJson(post(ApiPaths.PROJECTS),
                        toJson(Map.of("code", unique("RR"), "name", "Dự án phân quyền yêu cầu")))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }
}
