package com.tcm.desktop.feature.auth;

import com.tcm.common.dto.TemporaryPasswordResponse;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import com.tcm.desktop.api.ApiClient;
import com.tcm.desktop.navigation.View;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Admin cap tai khoan + mat khau tam: trang thai hien thi, JSON tu backend, bo man hinh dang ky. */
class AccountStatusTest {

    @Test
    void trangThaiTaiKhoan() {
        assertEquals("Hoạt động", UsersController.statusText(user(true, false)));
        assertEquals("Chờ đổi mật khẩu", UsersController.statusText(user(true, true)));
        assertEquals("Đã khóa", UsersController.statusText(user(false, true)));
    }

    @Test
    void docJsonMatKhauTam() throws Exception {
        String body = """
                {"user":{"id":7,"username":"an","email":"an@x.vn","fullName":"An","role":"TESTER",
                 "active":true,"mustChangePassword":true},"temporaryPassword":"Ab3defGhk9mn"}""";
        TemporaryPasswordResponse res = ApiClient.JSON.readValue(body, TemporaryPasswordResponse.class);
        assertTrue(res.user().mustChangePassword());
        assertEquals("Ab3defGhk9mn", res.temporaryPassword());
    }

    @Test
    void jsonThieuCoMustChangePassword_macDinhFalse() throws Exception {
        String body = """
                {"id":1,"username":"admin","email":"a@x.vn","fullName":"Admin","role":"ADMIN","active":true}""";
        UserDto u = ApiClient.JSON.readValue(body, UserDto.class);
        assertFalse(u.mustChangePassword());
        assertEquals(Role.ADMIN, u.role());
    }

    @Test
    void khongConManHinhDangKy() {
        assertTrue(Arrays.stream(View.values()).noneMatch(v -> v.name().contains("REGISTER")));
        assertTrue(Arrays.stream(View.values()).anyMatch(v -> v == View.CHANGE_PASSWORD));
    }

    private static UserDto user(boolean active, boolean mustChange) {
        return new UserDto(1L, "u", "u@x.vn", "U", Role.TESTER, active, mustChange);
    }
}
