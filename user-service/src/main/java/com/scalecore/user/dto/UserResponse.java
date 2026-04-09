package com.scalecore.user.dto;

import com.scalecore.user.entity.User;

import java.time.Instant;
import java.util.UUID;

// UserResponse.java — sortie
public record UserResponse(
        UUID    id,
        String  email,
        String  name,
        String  role,
        boolean active,
        String  phone,
        String  avatarUrl,
        String  bio,
        Instant createdAt
) {
    // Factory — convertit l'entité en DTO sans exposer passwordHash ni internals
    public static UserResponse from(User u) {
        return new UserResponse(
                u.id, u.email, u.name, u.role.name(), u.active,
                u.profile != null ? u.profile.phone     : null,
                u.profile != null ? u.profile.avatarUrl : null,
                u.profile != null ? u.profile.bio       : null,
                u.createdAt
        );
    }
}