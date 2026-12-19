package com.tcm.backend.auth;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.1 - dang nhap; tu dang ky da bi vo hieu (Admin cap tai khoan). */
class AuthIntegrationTest extends ApiTestSupport {

    private static final String LOGIN = ApiPaths.AUTH + "/login";
    private static final String REGISTER = ApiPaths.AUTH + "/register";

    @Test
    void dangNhapSaiMatKhau_tra401() throws Exception {
        TestUser user = newUser(Role.TESTER);
        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", user.username(), "password", "sai-mat-khau"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
    }

    @Test
    void dangNhapTaiKhoanKhongTonTai_tra401() throws Exception {
        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", unique("ghost"), "password", "secret123"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
    }

    @Test
    void dangNhapDeTrong_tra400() throws Exception {
        mvc.perform(withJson(post(LOGIN), "{\"username\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void taiKhoanBiKhoa_khongDangNhapDuoc_vaTokenCuMatHieuLuc() throws Exception {
        TestUser user = newUser(Role.TESTER);
        mvc.perform(patch(ApiPaths.USERS + "/" + user.id() + "/active").param("value", "false")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", user.username(), "password", DEFAULT_PASSWORD))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
        // token phat truoc khi bi khoa khong con dung duoc
        mvc.perform(as(user, get(ApiPaths.USERS + "/me")))
                .andExpect(status().isUnauthorized());

        // mo khoa lai -> dang nhap binh thuong
        mvc.perform(patch(ApiPaths.USERS + "/" + user.id() + "/active").param("value", "true")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk());
        login(user.username(), DEFAULT_PASSWORD);
    }

    @Test
    void dangKy_biChan403_vaKhongTaoTaiKhoan() throws Exception {
        String username = unique("new");
        mvc.perform(withJson(post(REGISTER), toJson(Map.of("username", username, "email", username + "@test.local",
                        "password", "secret123", "fullName", "Nguoi Moi"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REGISTRATION_DISABLED"));
        // khong co tai khoan nao duoc tao
        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", username, "password", "secret123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void dangKy_bodyRongCungBiChan403() throws Exception {
        mvc.perform(withJson(post(REGISTER), "{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REGISTRATION_DISABLED"));
    }

    @Test
    void dangNhap_tenDangNhapKhongPhanBietHoaThuong() throws Exception {
        TestUser user = newUser(Role.TESTER);
        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", user.username().toUpperCase(Locale.ROOT),
                        "password", DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value(user.username()));
    }

    @Test
    void taiKhoanCoSan_khongBiBatDoiMatKhau() throws Exception {
        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", "admin", "password", "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(false));
    }
}
