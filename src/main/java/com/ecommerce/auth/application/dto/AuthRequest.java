package com.ecommerce.auth.application.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Authentication Request DTO
 */
public record AuthRequest(
        @NotBlank(message = "Username is required")
        String username,
        
        @NotBlank(message = "Password is required")
        String password
) {}
