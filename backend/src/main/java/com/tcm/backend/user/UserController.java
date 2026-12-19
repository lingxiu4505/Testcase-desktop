package com.tcm.backend.user;

import com.tcm.backend.shared.CurrentUser;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TemporaryPasswordResponse;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Quyen truy cap theo URL khai bao trong SecurityConfig: /me cho moi nguoi, con lai chu yeu cho Admin. */
@RestController
@RequestMapping(ApiPaths.USERS)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** Admin + PM (PM can danh sach de them thanh vien du an). */
    @GetMapping
    public List<UserDto> list() {
        return userService.findAll();
    }

    /** Chi Admin: cap tai khoan moi, tra ve mat khau tam (hien 1 lan). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemporaryPasswordResponse create(@Valid @RequestBody CreateUserForm body) {
        return userService.create(body.toRequest());
    }

    /** Chi Admin: sinh mat khau tam moi, nguoi dung phai doi o lan dang nhap ke tiep. */
    @PostMapping("/{id}/reset-password")
    public TemporaryPasswordResponse resetPassword(@PathVariable Long id) {
        return userService.resetPassword(id);
    }

    @PatchMapping("/{id}/role")
    public UserDto changeRole(@PathVariable Long id, @RequestParam Role role) {
        return userService.changeRole(id, role);
    }

    @PatchMapping("/{id}/active")
    public UserDto setActive(@PathVariable Long id, @RequestParam boolean value) {
        return userService.setActive(id, value);
    }

    @GetMapping("/me")
    public UserDto me() {
        return UserMapper.toDto(CurrentUser.get());
    }

    @PutMapping("/me")
    public UserDto updateMe(@Valid @RequestBody ProfileForm body) {
        return userService.updateProfile(CurrentUser.get().getId(), body.fullName(), body.email());
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody PasswordForm body) {
        userService.changePassword(CurrentUser.get().getId(), body.oldPassword(), body.newPassword());
    }
}
