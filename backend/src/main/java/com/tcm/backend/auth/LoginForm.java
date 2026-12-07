package com.tcm.backend.auth;

import com.tcm.common.dto.LoginRequest;
import jakarta.validation.constraints.NotBlank;

/** Body dang nhap co rang buoc @Valid (cung cau truc JSON voi LoginRequest). */
public record LoginForm(
        @NotBlank(message = "Ten dang nhap khong duoc de trong") String username,
        @NotBlank(message = "Mat khau khong duoc de trong") String password
) {

    public LoginRequest toRequest() {
        return new LoginRequest(username.trim(), password);
    }
}
