package com.tcm.backend.auth;

import com.tcm.common.dto.RegisterRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body dang ky co rang buoc @Valid. Cung cau truc JSON voi RegisterRequest (common) - common
 * khong phu thuoc jakarta.validation nen rang buoc dat o backend.
 */
public record RegisterForm(
        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Size(min = 3, max = 50, message = "Tên đăng nhập dài 3-50 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Tên đăng nhập chỉ gồm chữ, số, '.', '_' hoặc '-'")
        String username,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        @Size(max = 120, message = "Email tối đa 120 ký tự")
        String email,

        @NotBlank(message = "Mật khẩu không được để trống")
        @Size(min = 6, max = 72, message = "Mật khẩu dài 6-72 ký tự")
        String password,

        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 120, message = "Họ tên tối đa 120 ký tự")
        String fullName
) {

    public RegisterRequest toRequest() {
        return new RegisterRequest(username.trim(), email.trim(), password, fullName.trim());
    }
}
