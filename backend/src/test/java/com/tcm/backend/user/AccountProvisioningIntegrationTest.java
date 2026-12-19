package com.tcm.backend.user;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.1, NFR03 - Admin cap tai khoan, mat khau tam, bat buoc doi mat khau. */
class AccountProvisioningIntegrationTest extends ApiTestSupport {

    private static final String PASSWORD = ApiPaths.USERS + "/me/password";
    /** >= 10 ky tu, co chu hoa, chu thuong, chu so. */
    private static final String TEMP_PASSWORD_RULE = "^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9]).{10,}$";

    @Test
    void adminTaoTaiKhoan_traMatKhauTamVaBatDoiMatKhau() throws Exception {
        String username = unique("acc");
        mvc.perform(withJson(post(ApiPaths.USERS), createJson(username, username + "@test.local", "DEVELOPER"))
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.username").value(username))
                .andExpect(jsonPath("$.user.role").value("DEVELOPER"))
                .andExpect(jsonPath("$.user.active").value(true))
                .andExpect(jsonPath("$.user.mustChangePassword").value(true))
                .andExpect(jsonPath("$.temporaryPassword", matchesPattern(TEMP_PASSWORD_RULE)));
    }

    @Test
    void userMoi_dangNhapDuocNhungMoiApiKhacTra403_denKhiDoiMatKhau() throws Exception {
        CreatedUser created = createUserByAdmin(Role.TESTER);

        String body = mvc.perform(withJson(post(ApiPaths.AUTH + "/login"),
                        toJson(Map.of("username", created.username(), "password", created.temporaryPassword()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String token = readJson(body).get("accessToken").asText();

        mvc.perform(get(ApiPaths.USERS + "/me").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"))
                .andExpect(jsonPath("$.message").value("Bạn cần đổi mật khẩu"));
        mvc.perform(get(ApiPaths.PROJECTS).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mvc.perform(withJson(put(ApiPaths.USERS + "/me"), toJson(Map.of("fullName", "X", "email", "x@test.local")))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        // API doi mat khau van goi duoc (sai mat khau tam -> loi nghiep vu, khong phai 403)
        mvc.perform(withJson(put(PASSWORD), toJson(Map.of("oldPassword", "sai", "newPassword", "MatKhauMoi1")))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        mvc.perform(withJson(put(PASSWORD),
                        toJson(Map.of("oldPassword", created.temporaryPassword(), "newPassword", "MatKhauMoi1")))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());

        // doi xong: co = false, cung token dung binh thuong
        mvc.perform(get(ApiPaths.USERS + "/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));
        mvc.perform(get(ApiPaths.PROJECTS).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        login(created.username(), "MatKhauMoi1");
    }

    @Test
    void nonAdmin_khongTaoDuocTaiKhoan_khongDatLaiDuocMatKhau() throws Exception {
        TestUser pm = newUser(Role.PROJECT_MANAGER);
        TestUser tester = newUser(Role.TESTER);
        TestUser dev = newUser(Role.DEVELOPER);
        String username = unique("hack");
        for (TestUser user : new TestUser[]{pm, tester, dev}) {
            mvc.perform(as(user, withJson(post(ApiPaths.USERS), createJson(username, username + "@test.local", "ADMIN"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
            mvc.perform(as(user, post(ApiPaths.USERS + "/" + tester.id() + "/reset-password")))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(withJson(post(ApiPaths.USERS), createJson(username, username + "@test.local", "ADMIN")))
                .andExpect(status().isUnauthorized());
        // khong co tai khoan nao duoc tao
        mvc.perform(withJson(post(ApiPaths.AUTH + "/login"), toJson(Map.of("username", username, "password", "x"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void taoTaiKhoan_trungTenKhacHoaThuong_tra400() throws Exception {
        TestUser existing = newUser(Role.TESTER);
        String upper = existing.username().toUpperCase(Locale.ROOT);
        mvc.perform(withJson(post(ApiPaths.USERS), createJson(upper, unique("other") + "@test.local", "TESTER"))
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
        mvc.perform(withJson(post(ApiPaths.USERS), createJson("ADMIN", unique("other") + "@test.local", "TESTER"))
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    }

    @Test
    void taoTaiKhoan_trungEmail_tra400() throws Exception {
        TestUser existing = newUser(Role.TESTER);
        mvc.perform(withJson(post(ApiPaths.USERS),
                        createJson(unique("other"), existing.username().toUpperCase(Locale.ROOT) + "@test.local", "TESTER"))
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void taoTaiKhoan_duLieuKhongHopLe_tra400KemChiTiet() throws Exception {
        String body = toJson(Map.of("username", "a b", "email", "khong-phai-email", "fullName", " "));
        mvc.perform(withJson(post(ApiPaths.USERS), body).header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details", hasItem(startsWith("username:"))))
                .andExpect(jsonPath("$.details", hasItem(startsWith("email:"))))
                .andExpect(jsonPath("$.details", hasItem(startsWith("fullName:"))))
                .andExpect(jsonPath("$.details", hasItem(startsWith("role:"))));
    }

    @Test
    void datLaiMatKhau_sinhMatKhauTamMoi_matKhauCuVaTokenCuBiChan() throws Exception {
        TestUser user = newUser(Role.TESTER);
        String body = mvc.perform(post(ApiPaths.USERS + "/" + user.id() + "/reset-password")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(user.id()))
                .andExpect(jsonPath("$.user.mustChangePassword").value(true))
                .andExpect(jsonPath("$.temporaryPassword", matchesPattern(TEMP_PASSWORD_RULE)))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String temp = readJson(body).get("temporaryPassword").asText();
        assertNotEquals(DEFAULT_PASSWORD, temp);

        mvc.perform(withJson(post(ApiPaths.AUTH + "/login"),
                        toJson(Map.of("username", user.username(), "password", DEFAULT_PASSWORD))))
                .andExpect(status().isUnauthorized());
        // token phat truoc khi dat lai cung phai doi mat khau
        mvc.perform(as(user, get(ApiPaths.PROJECTS)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        String token = login(user.username(), temp);
        mvc.perform(withJson(put(PASSWORD), toJson(Map.of("oldPassword", temp, "newPassword", "MatKhauMoi2")))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get(ApiPaths.PROJECTS).header("Authorization", bearer(token))).andExpect(status().isOk());
    }

    @Test
    void datLaiMatKhau_khongTuDatLaiChoMinh_vaUserKhongTonTai() throws Exception {
        TestUser admin = admin();
        mvc.perform(as(admin, post(ApiPaths.USERS + "/" + admin.id() + "/reset-password")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SELF_RESET"));
        mvc.perform(as(admin, post(ApiPaths.USERS + "/999999/reset-password")))
                .andExpect(status().isNotFound());
    }

    private String createJson(String username, String email, String role) throws Exception {
        return toJson(Map.of("username", username, "email", email, "fullName", "Nguoi Moi", "role", role));
    }
}
