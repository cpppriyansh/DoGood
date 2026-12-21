package com.dogood.user_service.dto;

import com.dogood.user_service.enums.Role;
import com.dogood.user_service.enums.UserStatus;

public record UserProfileResponse(
        Long userId,
        String fullName,
        String email,
        String phone,
        Role role,
        UserStatus status
) {
}
