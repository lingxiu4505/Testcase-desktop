package com.tcm.backend.user;

import com.tcm.common.dto.CreateUserRequest;
import com.tcm.common.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body Admin tao tai khoan (POST /users) co rang buoc @Valid. Cung cau truc JSON voi CreateUserRequest
 * (common) - common khong phu thuoc jakarta.validation nen rang buoc dat o backend.
 */
public record CreateUserForm(
        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Size(min = 3, max = 50, message = "Tên đăng nhập dài 3-50 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Tên đăng nhập chỉ gồm chữ, số, '.', '_' hoặc '-'")
        String username,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        @Size(max = 120, message = "Email tối đa 120 ký tự")
        String email,

        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 120, message = "Họ tên tối đa 120 ký tự")
        String fullName,

        @NotNull(message = "Chưa chọn vai trò")
        Role role
) {

    public CreateUserRequest toRequest() {
        return new CreateUserRequest(username.trim(), email.trim(), fullName.trim(), role);
    }
}
