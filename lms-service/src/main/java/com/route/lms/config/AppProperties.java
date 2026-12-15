package com.route.lms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Login login) {

    public record Jwt(String secret, long accessTokenMinutes) {
    }

    public record Cors(String allowedOrigin) {
    }

    public record Login(int maxFailedAttempts, long lockoutMinutes) {
    }
}