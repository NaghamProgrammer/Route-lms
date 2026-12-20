package com.route.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, String internalKey) {

    public record Jwt(String secret) {
    }
}