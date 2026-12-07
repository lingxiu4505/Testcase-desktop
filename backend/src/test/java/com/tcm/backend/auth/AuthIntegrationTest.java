package com.tcm.backend.auth;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.1 - dang ky, dang nhap. */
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

        mvc.perform(withJson(post(LOGIN), toJson(Map.of("username", user.username(), "password", "secret123"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
        // token phat truoc khi bi khoa khong con dung duoc
        mvc.perform(as(user, get(ApiPaths.USERS + "/me")))
                .andExpect(status().isUnauthorized());

        // mo khoa lai -> dang nhap binh thuong
        mvc.perform(patch(ApiPaths.USERS + "/" + user.id() + "/active").param("value", "true")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk());
        login(user.username(), "secret123");
    }

    @Test
    void dangKyThanhCong_vaiTroMacDinhTester() throws Exception {
        String username = unique("new");
        mvc.perform(withJson(post(REGISTER), registerJson(username, username + "@test.local")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.username").value(username))
                .andExpect(jsonPath("$.user.role").value("TESTER"));
    }

    @Test
    void dangKyTrungUsername_tra400() throws Exception {
        TestUser existing = newUser(Role.TESTER);
        mvc.perform(withJson(post(REGISTER), registerJson(existing.username(), unique("other") + "@test.local")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    }

    @Test
    void dangKyTrungEmail_tra400() throws Exception {
        TestUser existing = newUser(Role.TESTER);
        mvc.perform(withJson(post(REGISTER), registerJson(unique("other"), existing.username() + "@test.local")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void dangKyDuLieuKhongHopLe_tra400KemChiTiet() throws Exception {
        String body = toJson(Map.of("username", "a b", "email", "khong-phai-email", "password", "123", "fullName", " "));
        mvc.perform(withJson(post(REGISTER), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details", hasItem(startsWith("email:"))))
                .andExpect(jsonPath("$.details", hasItem(startsWith("password:"))))
                .andExpect(jsonPath("$.details", hasItem(startsWith("fullName:"))))
                .andExpect(jsonPath("$.details", hasItem(startsWith("username:"))));
    }

    private String registerJson(String username, String email) throws Exception {
        return toJson(Map.of("username", username, "email", email, "password", "secret123", "fullName", "Nguoi Moi"));
    }
}
