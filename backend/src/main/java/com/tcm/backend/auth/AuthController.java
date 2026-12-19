package com.tcm.backend.auth;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.AuthResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.AUTH)
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginForm form) {
        return authService.login(form.toRequest());
    }

    /** Da vo hieu (SRS 3.1, NFR03): luon tra 403 REGISTRATION_DISABLED, khong doc body. */
    @PostMapping("/register")
    public void register() {
        authService.rejectRegistration();
    }
}
