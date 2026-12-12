package com.tcm.backend.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body doi mat khau (cung cau truc JSON voi ChangePasswordRequest trong common). */
public record PasswordForm(
        @NotBlank(message = "Chưa nhập mật khẩu hiện tại")
        String oldPassword,

        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(min = 6, max = 72, message = "Mật khẩu mới dài 6-72 ký tự")
        String newPassword
) {
}
