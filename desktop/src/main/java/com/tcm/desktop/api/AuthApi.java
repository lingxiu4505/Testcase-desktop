package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.AuthResponse;
import com.tcm.common.dto.LoginRequest;

/** TV1 - Dang nhap. Khong con tu dang ky: tai khoan do Admin cap (UserApi.create). */
public final class AuthApi {
    private AuthApi() {
    }

    public static AuthResponse login(String username, String password) {
        return ApiClient.post(ApiPaths.AUTH + "/login", new LoginRequest(username, password), new TypeReference<>() { });
    }
}
