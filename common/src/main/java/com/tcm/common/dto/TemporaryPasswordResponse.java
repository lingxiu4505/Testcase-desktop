package com.tcm.common.dto;

/**
 * Ket qua tao tai khoan / dat lai mat khau. temporaryPassword chi tra ve DUY NHAT 1 lan
 * (backend chi luu ban BCrypt) de Admin chuyen cho thanh vien.
 */
public record TemporaryPasswordResponse(UserDto user, String temporaryPassword) {
}
