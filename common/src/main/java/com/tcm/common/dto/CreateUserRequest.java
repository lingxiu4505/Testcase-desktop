package com.tcm.common.dto;

import com.tcm.common.enums.Role;

/** Admin cap tai khoan moi: POST /users. Mat khau tam do he thong sinh, khong gui tu client. */
public record CreateUserRequest(String username, String email, String fullName, Role role) {
}
