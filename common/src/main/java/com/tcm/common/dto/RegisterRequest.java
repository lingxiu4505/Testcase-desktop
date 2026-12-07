package com.tcm.common.dto;

public record RegisterRequest(String username, String email, String password, String fullName) {
}
