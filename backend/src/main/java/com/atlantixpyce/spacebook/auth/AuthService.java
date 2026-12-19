package com.atlantixpyce.spacebook.auth;

import com.atlantixpyce.spacebook.auth.dto.LoginRequest;
import com.atlantixpyce.spacebook.auth.dto.RegisterRequest;
import com.atlantixpyce.spacebook.auth.dto.TokenResponse;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import com.atlantixpyce.spacebook.security.TokenService;
import com.atlantixpyce.spacebook.user.User;
import com.atlantixpyce.spacebook.user.UserRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokens;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager, TokenService tokens,
                       UserRepository users, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public TokenResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(normalize(req.email()), req.password()));
        return tokens.issue((AppUserPrincipal) auth.getPrincipal());
    }

    @Transactional
    public TokenResponse register(RegisterRequest req) {
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("EMAIL_TAKEN", "Email is already registered");
        }
        try {
            User user = users.saveAndFlush(User.newUser(email, passwordEncoder.encode(req.password())));
            return tokens.issue(AppUserPrincipal.from(user));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("EMAIL_TAKEN", "Email is already registered");
        }
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}