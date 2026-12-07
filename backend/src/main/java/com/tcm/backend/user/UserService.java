package com.tcm.backend.user;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/** TV1 - Quan ly danh sach tai khoan, phan quyen, thong tin ca nhan (SRS 3.1). */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userRepository.findAll(Sort.by("username")).stream().map(UserMapper::toDto).toList();
    }

    @Transactional
    public UserDto changeRole(Long userId, Role role) {
        User user = get(userId);
        if (isMe(userId) && role != user.getRole()) {
            // tranh Admin tu ha quyen roi mat quyen quan tri
            throw BusinessException.badRequest("SELF_ROLE_CHANGE", "Khong the tu doi vai tro cua chinh minh");
        }
        user.setRole(Objects.requireNonNull(role));
        return UserMapper.toDto(user);
    }

    @Transactional
    public UserDto setActive(Long userId, boolean active) {
        User user = get(userId);
        if (isMe(userId) && !active) {
            throw BusinessException.badRequest("SELF_LOCK", "Khong the tu khoa tai khoan cua chinh minh");
        }
        user.setActive(active);
        return UserMapper.toDto(user);
    }

    @Transactional
    public UserDto updateProfile(Long userId, String fullName, String email) {
        User user = get(userId);
        String newEmail = email.trim();
        if (userRepository.existsByEmailAndIdNot(newEmail, userId)) {
            throw BusinessException.badRequest("EMAIL_TAKEN", "Email da duoc su dung");
        }
        user.setFullName(fullName.trim());
        user.setEmail(newEmail);
        return UserMapper.toDto(user);
    }

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = get(userId);
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw BusinessException.badRequest("WRONG_PASSWORD", "Mat khau hien tai khong dung");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw BusinessException.badRequest("SAME_PASSWORD", "Mat khau moi phai khac mat khau hien tai");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
    }

    private boolean isMe(Long userId) {
        return CurrentUser.get().getId().equals(userId);
    }

    private User get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> BusinessException.notFound("User", id));
    }
}
