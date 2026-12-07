package com.tcm.backend.user;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** TV1 - Quan ly danh sach tai khoan, phan quyen (SRS 3.1). */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public List<UserDto> findAll() {
        return userRepository.findAll().stream().map(UserMapper::toDto).toList();
    }

    @Transactional
    public UserDto changeRole(Long userId, Role role) {
        User user = get(userId);
        user.setRole(role);
        return UserMapper.toDto(user);
    }

    @Transactional
    public UserDto setActive(Long userId, boolean active) {
        User user = get(userId);
        user.setActive(active);
        return UserMapper.toDto(user);
    }

    @Transactional
    public UserDto updateProfile(Long userId, String fullName, String email) {
        User user = get(userId);
        user.setFullName(fullName);
        user.setEmail(email);
        return UserMapper.toDto(user);
    }

    private User get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> BusinessException.notFound("User", id));
    }
}
