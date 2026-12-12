package com.tcm.backend.auth;

import com.tcm.common.dto.LoginRequest;
import jakarta.validation.constraints.NotBlank;

/** Body dang nhap co rang buoc @Valid (cung cau truc JSON voi LoginRequest). */
public record LoginForm(
        @NotBlank(message = "Tên đăng nhập không được để trống") String username,
        @NotBlank(message = "Mật khẩu không được để trống") String password
) {

    public LoginRequest toRequest() {
        return new LoginRequest(username.trim(), password);
    }
}
