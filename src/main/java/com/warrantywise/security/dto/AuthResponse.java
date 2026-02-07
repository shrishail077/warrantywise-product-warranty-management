package com.warrantywise.security.dto;

import com.warrantywise.security.UserRole;

import java.util.UUID;

/**
 * Authentication response containing the issued JWT bearer token and user identity.
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        UUID userId,
        String email,
        String fullName,
        UserRole role
) {
}
