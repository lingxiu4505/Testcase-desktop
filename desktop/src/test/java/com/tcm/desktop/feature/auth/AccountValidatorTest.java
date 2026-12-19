package com.tcm.desktop.feature.auth;

import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountValidatorTest {

    @Test
    void taoTaiKhoan_hopLe_khongCoLoi() {
        assertTrue(AccountValidator.validateNewAccount("tester_01", "a@b.vn", "Nguyen Van A", Role.TESTER).isEmpty());
    }

    @Test
    void taoTaiKhoan_deTrong_baoLoiTungTruong() {
        List<String> errors = AccountValidator.validateNewAccount(" ", null, "", null);
        assertEquals(List.of("Tên đăng nhập không được để trống", "Email không được để trống",
                "Họ tên không được để trống", "Chưa chọn vai trò"), errors);
    }

    @Test
    void taoTaiKhoan_usernameSaiDinhDang() {
        assertEquals(1, AccountValidator.validateNewAccount("ab", "a@b.vn", "A", Role.TESTER).size());
        assertEquals(1, AccountValidator.validateNewAccount("co dau cach", "a@b.vn", "A", Role.TESTER).size());
        assertEquals(1, AccountValidator.validateNewAccount("x".repeat(51), "a@b.vn", "A", Role.TESTER).size());
    }

    @Test
    void taoTaiKhoan_emailKhongHopLe() {
        assertEquals(List.of("Email không hợp lệ"),
                AccountValidator.validateNewAccount("user1", "khong-phai-email", "A", Role.DEVELOPER));
    }

    @Test
    void matKhau_bienDoDaiVaNhapLai() {
        assertTrue(AccountValidator.validateNewPassword("123456", "123456").isEmpty());          // bien duoi
        assertEquals(1, AccountValidator.validateNewPassword("12345", "12345").size());          // duoi bien
        assertTrue(AccountValidator.validateNewPassword("x".repeat(72), "x".repeat(72)).isEmpty()); // bien tren
        assertEquals(1, AccountValidator.validateNewPassword("x".repeat(73), "x".repeat(73)).size());
        assertEquals(List.of("Mật khẩu nhập lại không khớp"),
                AccountValidator.validateNewPassword("secret1", "secret2"));
    }
}
