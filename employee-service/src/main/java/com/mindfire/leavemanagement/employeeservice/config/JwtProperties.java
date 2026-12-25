package com.mindfire.leavemanagement.employeeservice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(@NotBlank String secret, @NotBlank String issuer, @Positive long expirationMinutes) {

    public long expirationSeconds() {
        return expirationMinutes * 60;
    }
}
