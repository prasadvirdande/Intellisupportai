package com.intellisupport.auth.dto;

public record LoginRequest(
        String email,
        String password
) {
}
