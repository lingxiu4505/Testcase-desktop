package com.tcm.backend.user;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.1 - quan ly tai khoan, phan quyen, thong tin ca nhan, doi mat khau. */
class UserIntegrationTest extends ApiTestSupport {

    private static final String PASSWORD = ApiPaths.USERS + "/me/password";

    @Test
    void doiMatKhau_saiMatKhauCu_tra400() throws Exception {
        TestUser user = newUser(Role.TESTER);
        mvc.perform(as(user, withJson(put(PASSWORD), toJson(Map.of("oldPassword", "sai", "newPassword", "moi123456")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
    }

    @Test
    void doiMatKhau_thanhCong_dangNhapBangMatKhauMoi() throws Exception {
        TestUser user = newUser(Role.DEVELOPER);
        mvc.perform(as(user, withJson(put(PASSWORD),
                        toJson(Map.of("oldPassword", "secret123", "newPassword", "moi123456")))))
                .andExpect(status().isNoContent());

        login(user.username(), "moi123456");
        mvc.perform(withJson(post(ApiPaths.AUTH + "/login"),
                        toJson(Map.of("username", user.username(), "password", "secret123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void doiMatKhau_matKhauMoiQuaNgan_tra400() throws Exception {
        TestUser user = newUser(Role.TESTER);
        mvc.perform(as(user, withJson(put(PASSWORD), toJson(Map.of("oldPassword", "secret123", "newPassword", "123")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void capNhatThongTinCaNhan() throws Exception {
        TestUser user = newUser(Role.TESTER);
        String email = unique("mail") + "@test.local";
        mvc.perform(as(user, withJson(put(ApiPaths.USERS + "/me"),
                        toJson(Map.of("fullName", "Ten Moi", "email", email)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ten Moi"))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void capNhatThongTinCaNhan_emailDaDung_tra400() throws Exception {
        TestUser user = newUser(Role.TESTER);
        TestUser other = newUser(Role.TESTER);
        mvc.perform(as(user, withJson(put(ApiPaths.USERS + "/me"),
                        toJson(Map.of("fullName", "Ten", "email", other.username() + "@test.local")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void danhSachTaiKhoan_phanQuyenTheoVaiTro() throws Exception {
        TestUser tester = newUser(Role.TESTER);
        TestUser pm = newUser(Role.PROJECT_MANAGER);

        mvc.perform(as(tester, get(ApiPaths.USERS)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(as(pm, get(ApiPaths.USERS))).andExpect(status().isOk());
        // PM chi xem, khong doi vai tro/khoa tai khoan duoc
        mvc.perform(as(pm, patch(ApiPaths.USERS + "/" + tester.id() + "/role").param("role", "ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(as(pm, patch(ApiPaths.USERS + "/" + tester.id() + "/active").param("value", "false")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminDoiVaiTro() throws Exception {
        TestUser user = newUser(Role.TESTER);
        mvc.perform(patch(ApiPaths.USERS + "/" + user.id() + "/role").param("role", "DEVELOPER")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DEVELOPER"));
    }

    @Test
    void adminKhongTuKhoaHoacTuHaQuyen() throws Exception {
        TestUser admin = admin();
        mvc.perform(as(admin, patch(ApiPaths.USERS + "/" + admin.id() + "/active").param("value", "false")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SELF_LOCK"));
        mvc.perform(as(admin, patch(ApiPaths.USERS + "/" + admin.id() + "/role").param("role", "TESTER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SELF_ROLE_CHANGE"));
    }

    @Test
    void chuaDangNhap_tra401() throws Exception {
        mvc.perform(get(ApiPaths.USERS + "/me")).andExpect(status().isUnauthorized());
    }
}
