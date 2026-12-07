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
        @NotBlank(message = "Ten dang nhap khong duoc de trong")
        @Size(min = 3, max = 50, message = "Ten dang nhap dai 3-50 ky tu")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Ten dang nhap chi gom chu, so, '.', '_' hoac '-'")
        String username,

        @NotBlank(message = "Email khong duoc de trong")
        @Email(message = "Email khong hop le")
        @Size(max = 120, message = "Email toi da 120 ky tu")
        String email,

        @NotBlank(message = "Mat khau khong duoc de trong")
        @Size(min = 6, max = 72, message = "Mat khau dai 6-72 ky tu")
        String password,

        @NotBlank(message = "Ho ten khong duoc de trong")
        @Size(max = 120, message = "Ho ten toi da 120 ky tu")
        String fullName
) {

    public RegisterRequest toRequest() {
        return new RegisterRequest(username.trim(), email.trim(), password, fullName.trim());
    }
}
