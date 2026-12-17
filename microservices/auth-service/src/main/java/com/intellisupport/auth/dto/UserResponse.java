package com.intellisupport.auth.dto;

public record UserResponse(
        int id,
        String name,
        String email,
        String role
) {}