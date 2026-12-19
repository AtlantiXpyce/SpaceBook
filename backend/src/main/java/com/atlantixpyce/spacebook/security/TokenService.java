package com.atlantixpyce.spacebook.security;

import com.atlantixpyce.spacebook.auth.dto.TokenResponse;
import com.atlantixpyce.spacebook.auth.dto.UserResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final JwtProperties props;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, JwtProperties props, Clock clock) {
        this.encoder = encoder;
        this.props = props;
        this.clock = clock;
    }

    public TokenResponse issue(AppUserPrincipal user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .issuedAt(now)
                .expiresAt(now.plus(props.expiration()))
                .subject(user.id().toString())
                .claim("email", user.email())
                .claim("roles", List.of(user.role().name()))
                .build();

        // Sin esta cabecera, Nimbus intentaría firmar con RS256 y fallaría
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new TokenResponse(token, "Bearer", props.expiration().toSeconds(),
                new UserResponse(user.id(), user.email(), user.role()));
    }
}