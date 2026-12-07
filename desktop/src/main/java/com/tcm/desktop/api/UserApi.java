package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.ChangePasswordRequest;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;

import java.util.List;

/** TV1 - Tai khoan: danh sach (Admin/PM), phan quyen, khoa (Admin), thong tin ca nhan. */
public final class UserApi {
    private UserApi() {
    }

    public static List<UserDto> list() {
        return ApiClient.get(ApiPaths.USERS, new TypeReference<>() { });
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
