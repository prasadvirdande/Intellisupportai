package com.intellisupport.auth.service;

import com.intellisupport.auth.dto.*;
import jakarta.validation.Valid;

public interface ServiceImpl {
    RegisterResponse register(@Valid RegisterRequest registerRequest);

    LoginResponse login(@Valid LoginRequest loginRequest);

    UserResponse getUserById(int id);
}
