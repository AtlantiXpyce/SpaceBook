package com.atlantixpyce.spacebook.auth.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}