package com.tcm.common.dto;

/** Doi mat khau cua chinh minh: PUT /users/me/password. */
public record ChangePasswordRequest(String oldPassword, String newPassword) {
}
