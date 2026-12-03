package com.gpdf.catalog.dto.response;

import com.gpdf.catalog.entity.User;
import com.gpdf.catalog.enums.UserRole;

public record UserResponseDto(
    Long id,
    String name,
    String username,
    UserRole role
) {
    public static UserResponseDto from(User user) {
        return new UserResponseDto(user.getId(), user.getName(), user.getUsername(), user.getRole());
    }
}
