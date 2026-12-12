package com.tcm.backend.auth;

import com.tcm.backend.config.JwtService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.user.User;
import com.tcm.backend.user.UserMapper;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.AuthResponse;
import com.tcm.common.dto.LoginRequest;
import com.tcm.common.dto.RegisterRequest;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** TV1 - Dang ky, dang nhap (SRS 3.1). Dang xuat: desktop xoa token khoi Session. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByUsername(req.username())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "Sai tên đăng nhập hoặc mật khẩu"));
        if (!user.isActive()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Tài khoản đã bị khóa");
        }
        return toResponse(user);
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.username())) {
            throw BusinessException.badRequest("USERNAME_TAKEN", "Tên đăng nhập đã tồn tại");
        }
        if (userRepository.existsByEmail(req.email())) {
            throw BusinessException.badRequest("EMAIL_TAKEN", "Email đã được sử dụng");
        }
        User user = new User();
        user.setUsername(req.username());
        user.setEmail(req.email());
        user.setFullName(req.fullName());
        user.setRole(Role.TESTER);   // vai tro mac dinh; Admin nang quyen sau
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        return toResponse(userRepository.save(user));
    }

    private AuthResponse toResponse(User user) {
        String token = jwtService.issue(user.getUsername(), user.getRole().name());
        return new AuthResponse(token, jwtService.ttlSeconds(), UserMapper.toDto(user));
    }
}
