package com.tcm.desktop.feature.auth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterValidatorTest {

    @Test
    void hopLe_khongCoLoi() {
        assertTrue(RegisterValidator.validate("tester_01", "a@b.vn", "Nguyen Van A", "secret1", "secret1").isEmpty());
    }

    @Test
    void deTrong_baoLoiTungTruong() {
        List<String> errors = RegisterValidator.validate(" ", null, "", "", "");
        assertTrue(errors.contains("Ten dang nhap khong duoc de trong"));
        assertTrue(errors.contains("Email khong duoc de trong"));
        assertTrue(errors.contains("Ho ten khong duoc de trong"));
        assertTrue(errors.contains("Mat khau dai 6-72 ky tu"));
    }

    @Test
    void usernameSaiDinhDang() {
        assertEquals(1, RegisterValidator.validate("ab", "a@b.vn", "A", "secret1", "secret1").size());
        assertEquals(1, RegisterValidator.validate("co dau cach", "a@b.vn", "A", "secret1", "secret1").size());
    }

    @Test
    void emailKhongHopLe() {
        assertEquals(List.of("Email khong hop le"),
                RegisterValidator.validate("user1", "khong-phai-email", "A", "secret1", "secret1"));
    }

    @Test
    void matKhau_bienDoDaiVaNhapLai() {
        assertTrue(RegisterValidator.validateNewPassword("123456", "123456").isEmpty());          // bien duoi
        assertEquals(1, RegisterValidator.validateNewPassword("12345", "12345").size());          // duoi bien
        assertTrue(RegisterValidator.validateNewPassword("x".repeat(72), "x".repeat(72)).isEmpty()); // bien tren
        assertEquals(1, RegisterValidator.validateNewPassword("x".repeat(73), "x".repeat(73)).size());
        assertEquals(List.of("Mat khau nhap lai khong khop"),
                RegisterValidator.validateNewPassword("secret1", "secret2"));
    }
}
