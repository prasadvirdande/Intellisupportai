package com.intellisupport.auth.dto;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        UserResponse user
) {}