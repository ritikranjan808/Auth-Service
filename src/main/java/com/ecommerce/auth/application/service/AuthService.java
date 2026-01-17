package com.ecommerce.auth.application.service;

import com.ecommerce.auth.application.dto.AuthRequest;
import com.ecommerce.auth.application.dto.AuthResponse;
import com.ecommerce.auth.application.dto.RegisterRequest;
import com.ecommerce.auth.domain.model.RefreshToken;
import com.ecommerce.auth.domain.model.User;
import com.ecommerce.auth.domain.repository.RefreshTokenRepository;
import com.ecommerce.auth.domain.repository.UserRepository;
import com.ecommerce.auth.infrastructure.security.JwtTokenProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Authentication Service
 * 
 * Handles user registration, authentication, and token management.
 */
@Service
public class AuthService {
    
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    
    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authenticationManager = authenticationManager;
    }
    
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already exists");
        }
        
        User user = new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password()),
                User.Role.CUSTOMER
        );
        
        user = userRepository.save(user);
        
        return generateTokenResponse(user);
    }
    
    @Transactional
    public AuthResponse login(AuthRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(),
                        request.password()
                )
        );
        
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        if (!user.getEnabled()) {
            throw new IllegalArgumentException("User account is disabled");
        }
        
        return generateTokenResponse(user);
    }
    
    @Transactional
    public AuthResponse refreshToken(String refreshTokenString) {
        if (!jwtTokenProvider.validateToken(refreshTokenString)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenString)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token not found"));
        
        if (refreshToken.getRevoked() || refreshToken.isExpired()) {
            throw new IllegalArgumentException("Refresh token is expired or revoked");
        }
        
        User user = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        // Revoke old token
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
        
        return generateTokenResponse(user);
    }
    
    @Transactional
    public void logout(String refreshTokenString) {
        refreshTokenRepository.findByToken(refreshTokenString)
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }
    
    private AuthResponse generateTokenResponse(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getUsername(),
                user.getRole().name()
        );
        
        String refreshTokenString = jwtTokenProvider.generateRefreshToken(user.getUsername());
        
        // Save refresh token
        RefreshToken refreshToken = new RefreshToken(
                refreshTokenString,
                user.getId(),
                LocalDateTime.now().plusDays(1)
        );
        refreshTokenRepository.save(refreshToken);
        
        return new AuthResponse(
                accessToken,
                refreshTokenString,
                "Bearer",
                3600L
        );
    }
}
