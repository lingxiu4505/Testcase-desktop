package com.tcm.backend.user;

import com.tcm.common.dto.UserDto;

public final class UserMapper {
    private UserMapper() {
    }

    public static UserDto toDto(User u) {
        return new UserDto(u.getId(), u.getUsername(), u.getEmail(), u.getFullName(), u.getRole(), u.isActive(),
                u.isMustChangePassword());
    }
}
