package com.scalecore.auth.dto;

// TokenResponse.java
public record TokenResponse(
    String token,
    String tokenType,   // "Bearer"
    long expiresIn,     // secondes
    String userId,
    String role
) {}