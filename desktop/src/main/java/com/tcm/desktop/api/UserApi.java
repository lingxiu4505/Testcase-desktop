package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.ChangePasswordRequest;
import com.tcm.common.dto.CreateUserRequest;
import com.tcm.common.dto.TemporaryPasswordResponse;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;

import java.util.List;

/** TV1 - Tai khoan: danh sach (Admin/PM), cap tai khoan, dat lai mat khau, phan quyen, khoa (Admin), thong tin ca nhan. */
public final class UserApi {
    private UserApi() {
    }

    public static List<UserDto> list() {
        return ApiClient.get(ApiPaths.USERS, new TypeReference<>() { });
    }

    /** Chi Admin: cap tai khoan moi; ket qua kem mat khau tam (chi tra ve 1 lan). */
    public static TemporaryPasswordResponse create(CreateUserRequest req) {
        return ApiClient.post(ApiPaths.USERS, req, new TypeReference<>() { });
    }

    /** Chi Admin: sinh mat khau tam moi, nguoi dung phai doi o lan dang nhap ke tiep. */
    public static TemporaryPasswordResponse resetPassword(long userId) {
        return ApiClient.post(ApiPaths.USERS + "/" + userId + "/reset-password", null, new TypeReference<>() { });
    }

    public static UserDto changeRole(long userId, Role role) {
        return ApiClient.patch(ApiPaths.USERS + "/" + userId + "/role?role=" + role.name(), new TypeReference<>() { });
    }

    public static UserDto setActive(long userId, boolean active) {
        return ApiClient.patch(ApiPaths.USERS + "/" + userId + "/active?value=" + active, new TypeReference<>() { });
    }

    public static UserDto me() {
        return ApiClient.get(ApiPaths.USERS + "/me", new TypeReference<>() { });
    }

    /** Chi fullName va email duoc cap nhat; cac field con lai bi backend bo qua. */
    public static UserDto updateMe(String fullName, String email) {
        UserDto body = new UserDto(null, null, email, fullName, null, true);
        return ApiClient.put(ApiPaths.USERS + "/me", body, new TypeReference<>() { });
    }

    public static void changePassword(String oldPassword, String newPassword) {
        ApiClient.put(ApiPaths.USERS + "/me/password", new ChangePasswordRequest(oldPassword, newPassword), null);
    }
}
