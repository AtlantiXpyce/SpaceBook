package com.atlantixpyce.spacebook.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.atlantixpyce.spacebook.user.Role;
import com.atlantixpyce.spacebook.user.User;

public record AppUserPrincipal(Long id, String email, String passwordHash, Role role)
        implements UserDetails {

    public static AppUserPrincipal from(User u) {
        return new AppUserPrincipal(u.getId(), u.getEmail(), u.getPasswordHash(), u.getRole());
    }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.name()));
    }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }

    public boolean isAdmin() { return role == Role.ROLE_ADMIN; }
    
}