package com.tcm.backend.project;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.2 - du an, thanh vien, module, phan cong + kiem tra quyen theo du an. */
class ProjectIntegrationTest extends ApiTestSupport {

    private static final String PROJECTS = ApiPaths.PROJECTS;

    // ------------------------------------------------------------ quyen theo du an

    @Test
    void nguoiNgoaiDuAn_truyCap_tra403() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser outsider = newUser(Role.TESTER);
        TestUser otherPm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);

        mvc.perform(as(outsider, get(PROJECTS + "/" + projectId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PROJECT_FORBIDDEN"));
        mvc.perform(as(outsider, get(modules(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(assignments(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(PROJECTS + "/" + projectId + "/members"))).andExpect(status().isForbidden());

        // PM khong thuoc du an cung khong sua/xoa/them module duoc
        mvc.perform(as(otherPm, withJson(put(PROJECTS + "/" + projectId), projectJson(unique("C"), "Sửa"))))
                .andExpect(status().isForbidden());
        mvc.perform(as(otherPm, delete(PROJECTS + "/" + projectId))).andExpect(status().isForbidden());
        mvc.perform(as(otherPm, withJson(post(modules(projectId)), "{\"name\":\"X\"}")))
                .andExpect(status().isForbidden());

        // danh sach du an cua nguoi ngoai khong chua du an nay
        mvc.perform(as(outsider, get(PROJECTS))).andExpect(jsonPath("$[?(@.id == " + projectId + ")]", hasSize(0)));
    }

    @Test
    void thanhVienVaAdmin_xemDuoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);

        mvc.perform(as(tester, get(PROJECTS + "/" + projectId))).andExpect(status().isOk());
        mvc.perform(as(tester, get(modules(projectId)))).andExpect(status().isOk());
        mvc.perform(as(tester, get(PROJECTS))).andExpect(jsonPath("$[?(@.id == " + projectId + ")]", hasSize(1)));
        mvc.perform(as(admin(), get(PROJECTS + "/" + projectId))).andExpect(status().isOk());
        mvc.perform(get(PROJECTS + "/" + projectId)).andExpect(status().isUnauthorized());
    }

    @Test
    void duAnKhongTonTai_tra404() throws Exception {
        mvc.perform(as(newUser(Role.TESTER), get(PROJECTS + "/987654321")))
                .andExpect(status().isNotFound());
    }

    @Test
    void testerKhongTaoDuocDuAn() throws Exception {
        mvc.perform(as(newUser(Role.TESTER), withJson(post(PROJECTS), projectJson(unique("C"), "Dự án"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void thanhVienKhongPhaiPM_khongQuanLyDuoc() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        // @PreAuthorize chan theo vai tro
        mvc.perform(as(tester, withJson(post(modules(projectId)), "{\"name\":\"X\"}")))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ CRUD du an + validation

    @Test
    void taoSuaXoaDuAn() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        String code = unique("E");
        mvc.perform(as(pm, withJson(put(PROJECTS + "/" + projectId), projectJson(code, "Ten moi"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.name").value("Ten moi"));
        mvc.perform(as(pm, delete(PROJECTS + "/" + projectId))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(PROJECTS + "/" + projectId))).andExpect(status().isNotFound());
    }

    @Test
    void xoaDuAn_coModuleDangDuocDung_xoaDuocHet() throws Exception {
        // Loi that tren MySQL: modules bi xoa (cascade) truoc requirements/test_cases dang tro toi -> 500
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long parent = createModule(pm, projectId, "Tài khoản", null);
        long child = createModule(pm, projectId, "Đăng nhập", parent);
        String reqBody = mvc.perform(as(pm, withJson(post(projectPath(ApiPaths.REQUIREMENTS, projectId)),
                        toJson(Map.of("code", "REQ-01", "title", "Đăng nhập", "content", "Mật khẩu 8-20 ký tự",
                                "moduleId", child)))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long reqId = readJson(reqBody).get("id").asLong();
        mvc.perform(as(pm, withJson(post(projectPath(ApiPaths.TEST_CASES, projectId)),
                        toJson(Map.of("name", "Mật khẩu 7 ký tự", "requirementId", reqId, "moduleId", child,
                                "steps", "1. Nhập mật khẩu", "expectedResult", "Báo lỗi", "priority", "HIGH")))))
                .andExpect(status().isCreated());
        mvc.perform(as(pm, withJson(post(assignments(projectId)), assignmentJson("Kiểm thử", tester.id(), parent))))
                .andExpect(status().isCreated());

        mvc.perform(as(pm, delete(PROJECTS + "/" + projectId))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(PROJECTS + "/" + projectId))).andExpect(status().isNotFound());
    }

    @Test
    void chiChuDuAnHoacAdminDuocXoa() throws Exception {
        TestUser owner = newUser(Role.PROJECT_MANAGER);
        TestUser coPm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(owner);
        addMember(owner, projectId, coPm);
        mvc.perform(as(coPm, delete(PROJECTS + "/" + projectId)))
                .andExpect(status().isForbidden());
        mvc.perform(as(admin(), delete(PROJECTS + "/" + projectId))).andExpect(status().isNoContent());
    }

    @Test
    void taoDuAn_duLieuKhongHopLe_tra400() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        mvc.perform(as(pm, withJson(post(PROJECTS), projectJson("", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details", hasSize(2)));

        Map<String, Object> badDates = new HashMap<>(Map.of("code", unique("D"), "name", "Ngay sai",
                "startDate", "2026-12-31", "endDate", "2026-01-01"));
        mvc.perform(as(pm, withJson(post(PROJECTS), toJson(badDates))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(org.hamcrest.Matchers.startsWith("dateRangeValid")));
    }

    @Test
    void taoDuAn_trungMa_tra400() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        String code = unique("DUP");
        mvc.perform(as(pm, withJson(post(PROJECTS), projectJson(code, "A")))).andExpect(status().isCreated());
        mvc.perform(as(pm, withJson(post(PROJECTS), projectJson(code, "B"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROJECT_CODE_TAKEN"));
    }

    // ------------------------------------------------------------ thanh vien

    @Test
    void quanLyThanhVien() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);

        mvc.perform(as(pm, get(PROJECTS + "/" + projectId + "/members")))
                .andExpect(jsonPath("$[*].username", containsInAnyOrder(pm.username(), tester.username())));

        mvc.perform(as(pm, delete(PROJECTS + "/" + projectId + "/members/" + pm.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("OWNER_REQUIRED"));

        mvc.perform(as(pm, delete(PROJECTS + "/" + projectId + "/members/" + tester.id())))
                .andExpect(status().isOk());
        // bi xoa khoi du an -> mat quyen truy cap
        mvc.perform(as(tester, get(PROJECTS + "/" + projectId))).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ module

    @Test
    void quanLyModule_suaXoaVaChongVongLap() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long projectId = createProject(pm);
        long parent = createModule(pm, projectId, "Đăng nhập", null);
        long child = createModule(pm, projectId, "Quên mật khẩu", parent);

        mvc.perform(as(pm, withJson(put(modules(projectId) + "/" + parent),
                        "{\"name\":\"Tai khoan\",\"description\":\"Mo ta\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tai khoan"));

        // cha khong the la con cua chinh no
        mvc.perform(as(pm, withJson(put(modules(projectId) + "/" + parent),
                        "{\"name\":\"Tai khoan\",\"parentId\":" + child + "}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MODULE_CYCLE"));

        mvc.perform(as(pm, withJson(put(modules(projectId) + "/" + child), "{\"name\":\" \"}")))
                .andExpect(status().isBadRequest());

        // con module con -> khong xoa duoc
        mvc.perform(as(pm, delete(modules(projectId) + "/" + parent)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MODULE_IN_USE"));
        mvc.perform(as(pm, delete(modules(projectId) + "/" + child))).andExpect(status().isNoContent());
        mvc.perform(as(pm, delete(modules(projectId) + "/" + parent))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(modules(projectId)))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void moduleCuaDuAnKhac_tra404() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        long p1 = createProject(pm);
        long p2 = createProject(pm);
        long moduleOfP1 = createModule(pm, p1, "M1", null);
        mvc.perform(as(pm, withJson(put(modules(p2) + "/" + moduleOfP1), "{\"name\":\"X\"}")))
                .andExpect(status().isNotFound());
        mvc.perform(as(pm, withJson(post(modules(p2)), "{\"name\":\"X\",\"parentId\":" + moduleOfP1 + "}")))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ phan cong

    @Test
    void phanCongNhiemVu_CRUD() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long moduleId = createModule(pm, projectId, "Gio hang", null);

        String body = mvc.perform(as(pm, withJson(post(assignments(projectId)),
                        assignmentJson("Kiem thu gio hang", tester.id(), moduleId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.moduleName").value("Gio hang"))
                .andExpect(jsonPath("$.assigneeId").value(tester.id()))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long id = readJson(body).get("id").asLong();

        mvc.perform(as(pm, withJson(put(assignments(projectId) + "/" + id),
                        assignmentJson("Kiem thu gio hang v2", tester.id(), null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Kiem thu gio hang v2"))
                .andExpect(jsonPath("$.moduleId").doesNotExist());

        mvc.perform(as(tester, get(assignments(projectId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // module dang duoc phan cong -> khong xoa duoc
        mvc.perform(as(pm, withJson(put(assignments(projectId) + "/" + id),
                assignmentJson("Kiem thu gio hang v3", tester.id(), moduleId)))).andExpect(status().isOk());
        mvc.perform(as(pm, delete(modules(projectId) + "/" + moduleId))).andExpect(status().isConflict());

        mvc.perform(as(pm, delete(assignments(projectId) + "/" + id))).andExpect(status().isNoContent());
        mvc.perform(as(pm, get(assignments(projectId)))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void phanCong_nguoiNgoaiDuAn_tra400() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser outsider = newUser(Role.TESTER);
        long projectId = createProject(pm);
        mvc.perform(as(pm, withJson(post(assignments(projectId)), assignmentJson("Task", outsider.id(), null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_MEMBER"));
        mvc.perform(as(pm, withJson(post(assignments(projectId)), "{\"title\":\"Task\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_REQUIRED"));
    }

    @Test
    void capNhatTrangThaiPhanCong_chiNguoiDuocGiaoHoacPM() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser assignee = newUser(Role.TESTER);
        TestUser otherTester = newUser(Role.TESTER);
        long projectId = createProject(pm);
        addMember(pm, projectId, assignee);
        addMember(pm, projectId, otherTester);
        String body = mvc.perform(as(pm, withJson(post(assignments(projectId)),
                        assignmentJson("Task", assignee.id(), null))))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long id = readJson(body).get("id").asLong();
        String statusUrl = assignments(projectId) + "/" + id + "/status";

        mvc.perform(as(assignee, patch(statusUrl).param("value", "IN_PROGRESS")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(as(otherTester, patch(statusUrl).param("value", "DONE")))
                .andExpect(status().isForbidden());
        mvc.perform(as(pm, patch(statusUrl).param("value", "DONE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
        // tester khong xoa duoc phan cong
        mvc.perform(as(assignee, delete(assignments(projectId) + "/" + id))).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ helper

    private long createProject(TestUser owner) throws Exception {
        String body = mvc.perform(as(owner, withJson(post(PROJECTS), projectJson(unique("P"), "Du an test"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    private void addMember(TestUser manager, long projectId, TestUser member) throws Exception {
        mvc.perform(as(manager, post(PROJECTS + "/" + projectId + "/members/" + member.id())))
                .andExpect(status().isOk());
    }

    private long createModule(TestUser manager, long projectId, String name, Long parentId) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("parentId", parentId);
        String body = mvc.perform(as(manager, withJson(post(modules(projectId)), toJson(m))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    private String projectJson(String code, String name) throws Exception {
        return toJson(Map.of("code", code, "name", name));
    }

    private String assignmentJson(String title, long assigneeId, Long moduleId) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        m.put("assigneeId", assigneeId);
        m.put("moduleId", moduleId);
        m.put("dueDate", "2027-01-15");
        return toJson(m);
    }

    private static String modules(long projectId) {
        return ApiPaths.MODULES.replace("{projectId}", String.valueOf(projectId));
    }

    private static String projectPath(String template, long projectId) {
        return template.replace("{projectId}", String.valueOf(projectId));
    }

    private static String assignments(long projectId) {
        return ApiPaths.ASSIGNMENTS.replace("{projectId}", String.valueOf(projectId));
    }
}
