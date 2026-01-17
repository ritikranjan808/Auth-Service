package com.ecommerce.auth.application.dto;

/**
 * Authentication Response DTO
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        Long expiresIn
) {}
