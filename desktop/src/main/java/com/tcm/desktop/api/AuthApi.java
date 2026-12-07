package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.AuthResponse;
import com.tcm.common.dto.LoginRequest;
import com.tcm.common.dto.RegisterRequest;

public final class AuthApi {
    private AuthApi() {
    }

    public static AuthResponse login(String username, String password) {
        return ApiClient.post(ApiPaths.AUTH + "/login", new LoginRequest(username, password), new TypeReference<>() { });
    }

    public static AuthResponse register(RegisterRequest req) {
        return ApiClient.post(ApiPaths.AUTH + "/register", req, new TypeReference<>() { });
    }
}
