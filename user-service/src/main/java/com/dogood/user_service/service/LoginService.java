package com.dogood.user_service.service;

import com.dogood.user_service.dto.LoginRequest;
import com.dogood.user_service.dto.LoginResponse;
import com.dogood.user_service.entities.User;
import com.dogood.user_service.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class LoginService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LoginService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);

        return users.findByEmail(email)
                .filter(user -> passwordEncoder.matches(request.password(), user.getPasswordHash()))
                .filter(User::isActive)
                .map(jwtService::issueAccessToken)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
    }
}
