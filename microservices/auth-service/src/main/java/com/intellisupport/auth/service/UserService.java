package com.intellisupport.auth.service;
import com.intellisupport.auth.dto.*;
import com.intellisupport.auth.entity.Role;
import com.intellisupport.auth.entity.User;
import com.intellisupport.auth.jwt.JwtService;
import com.intellisupport.auth.repository.UserRepository;
import com.intellisupport.auth.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements ServiceImpl {

    private final UserRepository userRepo;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest registerRequest) {

        String email = registerRequest.getEmail()
                .trim()
                .toLowerCase();

        if (userRepo.existsByEmail(email)) {
            throw new IllegalArgumentException("User already exists");
        }

        User user = new User();

        user.setUsername(registerRequest.getUsername().trim());
        user.setEmail(email);
        user.setPassword(
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                        .encode(registerRequest.getPassword())
        );
        user.setRole(Role.CUSTOMER);

        userRepo.save(user);

        log.info("User registered successfully");

        return new RegisterResponse("Registration successful!");
    }

    @Override
    public LoginResponse login(LoginRequest loginRequest) {

        String email = loginRequest.email()
                .trim()
                .toLowerCase();

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                loginRequest.password()
                        )
                );


        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        User user = userDetails.getUser();


        String accessToken = jwtService.generateAccessToken(
                user.getEmail(),
                user.getRole().name()
        );


        String refreshToken = jwtService.generateRefreshToken(
                user.getEmail()
        );


        UserResponse userInfo = new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );

        log.info("User login successful");

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                userInfo
        );
    }
    public UserResponse getUserById(int id) {

        User user = userRepo.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}