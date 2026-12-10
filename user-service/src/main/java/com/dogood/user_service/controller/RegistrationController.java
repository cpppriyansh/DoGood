package com.dogood.user_service.controller;

import com.dogood.user_service.dto.RegisterUserRequest;
import com.dogood.user_service.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegistrationController {
    public static final String REGISTRATION_PATH = "/api/users/register";

    private final RegistrationService registration;

    public RegistrationController(RegistrationService registration) {
        this.registration = registration;
    }

    @PostMapping(REGISTRATION_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@Valid @RequestBody RegisterUserRequest request) {
        return new RegistrationResponse(registration.register(request));
    }

    public record RegistrationResponse(Long userId) {
    }
}
