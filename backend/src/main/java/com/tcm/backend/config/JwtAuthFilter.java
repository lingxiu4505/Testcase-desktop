package com.tcm.backend.config;

import com.tcm.backend.user.User;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.api.ApiPaths;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ApiErrorWriter errorWriter;

    /** Duong dan duy nhat tai khoan mustChangePassword duoc goi (ngoai /auth/** cong khai). */
    static final String CHANGE_PASSWORD_PATH = ApiPaths.USERS + "/me/password";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            User user = null;
            try {
                String username = jwtService.verify(header.substring(7));
                user = userRepository.findByUsername(username).filter(User::isActive).orElse(null);
            } catch (JwtException ignored) {
                // token sai/het han -> request se bi 401 o tang security
            }
            if (user != null) {
                if (user.isMustChangePassword() && !allowedWhilePasswordChangeRequired(request)) {
                    // mat khau tam (Admin cap / dat lai): chan moi API cho den khi doi mat khau
                    errorWriter.write(response, HttpStatus.FORBIDDEN, "PASSWORD_CHANGE_REQUIRED",
                            "Bạn cần đổi mật khẩu");
                    return;
                }
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
            }
        }
        chain.doFilter(request, response);
    }

    static boolean allowedWhilePasswordChangeRequired(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals(ApiPaths.AUTH) || path.startsWith(ApiPaths.AUTH + "/")) {
            return true;   // dang nhap lai van duoc
        }
        return HttpMethod.PUT.matches(request.getMethod()) && path.equals(CHANGE_PASSWORD_PATH);
    }
}
