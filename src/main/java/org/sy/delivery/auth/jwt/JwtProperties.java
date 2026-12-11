package org.sy.delivery.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "delivery.jwt")
public record JwtProperties(
        String secret,
        Duration accessTokenValidity,   // Access Token 유효 시간
        Duration refreshTokenValidity   // Refresh Token 유효 시간
) {
}
