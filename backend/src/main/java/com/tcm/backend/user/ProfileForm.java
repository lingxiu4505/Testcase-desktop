package com.tcm.backend.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body cap nhat thong tin ca nhan (PUT /users/me); cac field khac cua UserDto bi bo qua. */
public record ProfileForm(
        @NotBlank(message = "Ho ten khong duoc de trong")
        @Size(max = 120, message = "Ho ten toi da 120 ky tu")
        String fullName,

        @NotBlank(message = "Email khong duoc de trong")
        @Email(message = "Email khong hop le")
        @Size(max = 120, message = "Email toi da 120 ky tu")
        String email
) {
}
