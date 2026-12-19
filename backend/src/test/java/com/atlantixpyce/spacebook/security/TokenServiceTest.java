package com.atlantixpyce.spacebook.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlantixpyce.spacebook.auth.dto.TokenResponse;
import com.atlantixpyce.spacebook.user.Role;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

class TokenServiceTest {

    private static final String SECRET = "test-secret-0123456789-0123456789-abc";
    private static final AppUserPrincipal USER =
            new AppUserPrincipal(2L, "user@spacebook.dev", "password-hash", Role.ROLE_USER);

    // El decoder valida la caducidad con la hora real del sistema
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final JwtConfig config = new JwtConfig();
    private final JwtProperties props = properties(SECRET, "spacebook");
    private final JwtDecoder decoder = config.jwtDecoder(config.jwtSigningKey(props), props);

    @Test
    void issuedTokenCarriesIdentityAndRoleButNoPassword() {
        TokenResponse response = issue(props, now);

        Jwt jwt = decoder.decode(response.accessToken());
        assertThat(jwt.getSubject()).isEqualTo("2");
        assertThat(jwt.getExpiresAt()).isEqualTo(now.plus(Duration.ofHours(1)));
        assertThat(jwt.getClaims()).containsOnlyKeys("iss", "iat", "exp", "sub", "email", "roles");
        assertThat(response.expiresIn()).isEqualTo(3600);
    }

    @Test
    void tokenIsConvertedBackToTheSameUser() {
        Jwt jwt = decoder.decode(issue(props, now).accessToken());

        Authentication authentication = new JwtPrincipalConverter().convert(jwt);

        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal())
                .isEqualTo(new AppUserPrincipal(2L, "user@spacebook.dev", null, Role.ROLE_USER));
        assertThat(authentication.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
    }

    @Test
    void rejectsExpiredToken() {
        assertRejected(issue(props, now.minus(Duration.ofHours(3))));
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        assertRejected(issue(properties("another-secret-0123456789-0123456789", "spacebook"), now));
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        assertRejected(issue(properties(SECRET, "someone-else"), now));
    }

    @Test
    void refusesToStartWithAShortSecret() {
        assertThatThrownBy(() -> config.jwtSigningKey(properties("too-short", "spacebook")))
                .isInstanceOf(IllegalStateException.class);
    }

    private void assertRejected(TokenResponse response) {
        assertThatThrownBy(() -> decoder.decode(response.accessToken())).isInstanceOf(JwtException.class);
    }

    private TokenResponse issue(JwtProperties properties, Instant at) {
        return new TokenService(config.jwtEncoder(config.jwtSigningKey(properties)), properties,
                Clock.fixed(at, ZoneOffset.UTC)).issue(USER);
    }

    private static JwtProperties properties(String secret, String issuer) {
        return new JwtProperties(secret, Duration.ofHours(1), issuer);
    }
}
