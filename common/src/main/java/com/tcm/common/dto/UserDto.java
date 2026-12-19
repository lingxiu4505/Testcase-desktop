package com.tcm.common.dto;

import com.tcm.common.enums.Role;

/**
 * @param mustChangePassword true = tai khoan moi duoc Admin cap / vua dat lai mat khau, phai doi mat khau
 *                           truoc khi dung cac chuc nang khac.
 */
public record UserDto(Long id, String username, String email, String fullName, Role role, boolean active,
                      boolean mustChangePassword) {

    /** Giu tuong thich voi code cu (chua co co mustChangePassword). */
    public UserDto(Long id, String username, String email, String fullName, Role role, boolean active) {
        this(id, username, email, fullName, role, active, false);
    }
}
