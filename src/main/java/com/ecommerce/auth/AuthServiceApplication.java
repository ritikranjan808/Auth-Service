package com.ecommerce.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Authentication Service
 * 
 * Handles user authentication and authorization using OAuth2/OIDC.
 * Issues JWT access and refresh tokens.
 * Implements RBAC (Role-Based Access Control) with ADMIN and CUSTOMER roles.
 */
@SpringBootApplication
public class AuthServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
