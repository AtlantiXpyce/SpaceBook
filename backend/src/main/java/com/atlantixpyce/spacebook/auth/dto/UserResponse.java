package com.atlantixpyce.spacebook.auth.dto;

import com.atlantixpyce.spacebook.user.Role;

public record UserResponse(Long id, String email, Role role) {}