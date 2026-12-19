package com.atlantixpyce.spacebook.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("spacebook.jwt")
public record JwtProperties(String secret, Duration expiration, String issuer) {}