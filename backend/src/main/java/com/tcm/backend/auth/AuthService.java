package com.tcm.backend.auth;

import com.tcm.backend.config.JwtService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.user.User;
import com.tcm.backend.user.UserMapper;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.AuthResponse;
import com.tcm.common.dto.LoginRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * TV1 - Dang nhap (SRS 3.1). Tu dang ky da bi bo: Admin cap tai khoan (UserService.create).
 * Dang xuat: desktop xoa token khoi Session. Tai khoan mustChangePassword van dang nhap duoc,
 * nhung JwtAuthFilter chi cho goi API doi mat khau.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse login(LoginRequest req) {
        // so trung khong phan biet hoa thuong; uu tien ban khop chinh xac neu DB cu co ca "An" va "an"
        User user = userRepository.findByUsername(req.username())
                .or(() -> userRepository.findFirstByUsernameIgnoreCaseOrderByIdAsc(req.username()))
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "Sai tên đăng nhập hoặc mật khẩu"));
        if (!user.isActive()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Tài khoản đã bị khóa");
        }
        return toResponse(user);
    }

    /** SRS 3.1, NFR03: khong cho tu dang ky - tai khoan do Admin cap (POST /users). */
    public void rejectRegistration() {
        throw new BusinessException(HttpStatus.FORBIDDEN, "REGISTRATION_DISABLED",
                "Hệ thống không cho phép tự đăng ký. Vui lòng liên hệ Admin để được cấp tài khoản");
    }

    private AuthResponse toResponse(User user) {
        String token = jwtService.issue(user.getUsername(), user.getRole().name());
        return new AuthResponse(token, jwtService.ttlSeconds(), UserMapper.toDto(user));
    }
}
