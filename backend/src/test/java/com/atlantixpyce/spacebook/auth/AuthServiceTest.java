package com.atlantixpyce.spacebook.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.atlantixpyce.spacebook.auth.dto.LoginRequest;
import com.atlantixpyce.spacebook.auth.dto.RegisterRequest;
import com.atlantixpyce.spacebook.auth.dto.TokenResponse;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import com.atlantixpyce.spacebook.security.TokenService;
import com.atlantixpyce.spacebook.user.Role;
import com.atlantixpyce.spacebook.user.User;
import com.atlantixpyce.spacebook.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final TokenResponse TOKEN = new TokenResponse("token", "Bearer", 3600, null);

    @Mock private AuthenticationManager authenticationManager;
    @Mock private TokenService tokens;
    @Mock private UserRepository users;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private AuthService service;

    @Captor private ArgumentCaptor<Authentication> authentication;
    @Captor private ArgumentCaptor<User> savedUser;

    @Test
    void loginNormalizesEmailAndIssuesToken() {
        AppUserPrincipal principal = new AppUserPrincipal(2L, "ana@spacebook.dev", "hash", Role.ROLE_USER);
        when(authenticationManager.authenticate(any())).thenReturn(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        when(tokens.issue(principal)).thenReturn(TOKEN);

        assertThat(service.login(new LoginRequest("Ana@SpaceBook.dev", "secret123"))).isSameAs(TOKEN);

        verify(authenticationManager).authenticate(authentication.capture());
        assertThat(authentication.getValue().getName()).isEqualTo("ana@spacebook.dev");
    }

    @Test
    void loginWithBadCredentialsIssuesNoToken() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> service.login(new LoginRequest("ana@spacebook.dev", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokens);
    }

    @Test
    void registerStoresHashedPasswordAndAlwaysUserRole() {
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(users.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(tokens.issue(any())).thenReturn(TOKEN);

        assertThat(service.register(new RegisterRequest("Ana@SpaceBook.dev", "secret123"))).isSameAs(TOKEN);

        verify(users).saveAndFlush(savedUser.capture());
        assertThat(savedUser.getValue().getEmail()).isEqualTo("ana@spacebook.dev");
        assertThat(savedUser.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(savedUser.getValue().getRole()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    void registerRejectsExistingEmail() {
        when(users.existsByEmail("ana@spacebook.dev")).thenReturn(true);

        assertEmailTaken();
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void registerHandlesTwoSimultaneousRequestsWithTheSameEmail() {
        when(users.existsByEmail("ana@spacebook.dev")).thenReturn(false);
        when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique violation"));

        assertEmailTaken();
        verifyNoInteractions(tokens);
    }

    private void assertEmailTaken() {
        assertThatThrownBy(() -> service.register(new RegisterRequest("ana@spacebook.dev", "secret123")))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "EMAIL_TAKEN");
    }
}
