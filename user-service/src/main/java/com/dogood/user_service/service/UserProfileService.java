package com.dogood.user_service.service;

import com.dogood.user_service.dto.UserProfileResponse;
import com.dogood.user_service.entities.User;
import com.dogood.user_service.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfileService {
    private final UserRepository users;

    public UserProfileService(UserRepository users) {
        this.users = users;
    }

    public UserProfileResponse getProfile(String subject) {
        long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        User user = users.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        return new UserProfileResponse(user.getUserId(), user.getFullName(), user.getEmail(),
                user.getPhone(), user.getRole(), user.getStatus());
    }
}
