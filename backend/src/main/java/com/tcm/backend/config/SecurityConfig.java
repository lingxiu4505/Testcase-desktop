package com.tcm.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcm.common.api.ApiError;
import com.tcm.common.api.ApiPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@Configuration
@EnableMethodSecurity   // cho phep @PreAuthorize("hasRole('ADMIN')") tren controller/service
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(ApiPaths.AUTH + "/**").permitAll()
                        // thong tin ca nhan, doi mat khau: moi nguoi dung da dang nhap
                        .requestMatchers(ApiPaths.USERS + "/me", ApiPaths.USERS + "/me/**").authenticated()
                        // PM can xem danh sach tai khoan de them thanh vien du an
                        .requestMatchers(HttpMethod.GET, ApiPaths.USERS)
                                .hasAnyRole("ADMIN", "PROJECT_MANAGER")
                        .requestMatchers(ApiPaths.USERS + "/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler(jsonAccessDenied()))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** 403 o tang URL cung tra ApiError (giong GlobalExceptionHandler) de desktop hien thong bao (NFR07). */
    private AccessDeniedHandler jsonAccessDenied() {
        return (request, response, ex) -> {
            ApiError body = new ApiError(Instant.now(), HttpStatus.FORBIDDEN.value(), "FORBIDDEN",
                    "Ban khong co quyen thuc hien thao tac nay", List.of());
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            objectMapper.writeValue(response.getOutputStream(), body);
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
