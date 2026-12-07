package com.tcm.backend.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body doi mat khau (cung cau truc JSON voi ChangePasswordRequest trong common). */
public record PasswordForm(
        @NotBlank(message = "Chua nhap mat khau hien tai")
        String oldPassword,

        @NotBlank(message = "Mat khau moi khong duoc de trong")
        @Size(min = 6, max = 72, message = "Mat khau moi dai 6-72 ky tu")
        String newPassword
) {
}
