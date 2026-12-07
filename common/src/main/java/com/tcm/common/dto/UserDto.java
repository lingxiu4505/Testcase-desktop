package com.tcm.common.dto;

import com.tcm.common.enums.Role;

public record UserDto(Long id, String username, String email, String fullName, Role role, boolean active) {
}
