package com.dogood.user_service.service;

import com.dogood.user_service.dto.RegisterUserRequest;
import com.dogood.user_service.entities.User;
import com.dogood.user_service.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class RegistrationService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public Long register(RegisterUserRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw duplicateEmail();
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = User.registerDonor(request.fullName().strip(), email, passwordHash, request.phone());
        try {
            return users.save(user).getUserId();
        } catch (DataIntegrityViolationException exception) {
            if (users.existsByEmail(email)) {
                throw duplicateEmail();
            }
            throw exception;
        }
    }

    private ResponseStatusException duplicateEmail() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
    }
}
