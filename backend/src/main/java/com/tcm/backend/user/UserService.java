package com.tcm.backend.user;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.common.dto.CreateUserRequest;
import com.tcm.common.dto.TemporaryPasswordResponse;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
    private final TemporaryPasswordGenerator passwordGenerator;

    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userRepository.findAll(Sort.by("username")).stream().map(UserMapper::toDto).toList();
    }

    /**
     * Admin cap tai khoan (thay cho tu dang ky): he thong sinh mat khau tam, tra ve 1 lan duy nhat;
     * nguoi dung phai doi mat khau o lan dang nhap dau.
     */
    @Transactional
    public TemporaryPasswordResponse create(CreateUserRequest req) {
        if (userRepository.existsByUsernameIgnoreCase(req.username())) {
            throw BusinessException.badRequest("USERNAME_TAKEN", "Tên đăng nhập đã tồn tại");
        }
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw BusinessException.badRequest("EMAIL_TAKEN", "Email đã được sử dụng");
        }
        String tempPassword = passwordGenerator.generate();
        User user = new User();
        user.setUsername(req.username());
        user.setEmail(req.email());
        user.setFullName(req.fullName());
        user.setRole(Objects.requireNonNull(req.role()));
        user.setPasswordHash(passwordEncoder.encode(tempPassword));
        user.setMustChangePassword(true);
        User saved;
        try {
            saved = userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            // 2 Admin tao cung luc vuot qua buoc kiem tra tren -> rang buoc UNIQUE cua DB chan lai
            throw BusinessException.badRequest("ACCOUNT_TAKEN", "Tên đăng nhập hoặc email đã tồn tại");
        }
        return new TemporaryPasswordResponse(UserMapper.toDto(saved), tempPassword);
    }

    /** Admin dat lai mat khau: sinh mat khau tam moi, bat buoc doi o lan dang nhap ke tiep. */
    @Transactional
    public TemporaryPasswordResponse resetPassword(Long userId) {
        User user = get(userId);
        if (isMe(userId)) {
            throw BusinessException.badRequest("SELF_RESET",
                    "Không thể tự đặt lại mật khẩu của chính mình, hãy dùng chức năng đổi mật khẩu");
        }
        String tempPassword = passwordGenerator.generate();
        user.setPasswordHash(passwordEncoder.encode(tempPassword));
        user.setMustChangePassword(true);
        return new TemporaryPasswordResponse(UserMapper.toDto(user), tempPassword);
    }

    @Transactional
    public UserDto changeRole(Long userId, Role role) {
        User user = get(userId);
        if (isMe(userId) && role != user.getRole()) {
            // tranh Admin tu ha quyen roi mat quyen quan tri
            throw BusinessException.badRequest("SELF_ROLE_CHANGE", "Không thể tự đổi vai trò của chính mình");
        }
        user.setRole(Objects.requireNonNull(role));
        return UserMapper.toDto(user);
    }

    @Transactional
    public UserDto setActive(Long userId, boolean active) {
        User user = get(userId);
        if (isMe(userId) && !active) {
            throw BusinessException.badRequest("SELF_LOCK", "Không thể tự khóa tài khoản của chính mình");
        }
        user.setActive(active);
        return UserMapper.toDto(user);
    }

    @Transactional
    public UserDto updateProfile(Long userId, String fullName, String email) {
        User user = get(userId);
        String newEmail = email.trim();
        if (userRepository.existsByEmailAndIdNot(newEmail, userId)) {
            throw BusinessException.badRequest("EMAIL_TAKEN", "Email đã được sử dụng");
        }
        user.setFullName(fullName.trim());
        user.setEmail(newEmail);
        return UserMapper.toDto(user);
    }

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = get(userId);
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw BusinessException.badRequest("WRONG_PASSWORD", "Mật khẩu hiện tại không đúng");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw BusinessException.badRequest("SAME_PASSWORD", "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
    }

    private boolean isMe(Long userId) {
        return CurrentUser.get().getId().equals(userId);
    }

    private User get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> BusinessException.notFound("User", id));
    }
}
