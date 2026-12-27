package com.mindfire.leavemanagement.leaveservice.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.employee-service")
public record EmployeeServiceProperties(@NotBlank String url) {}
