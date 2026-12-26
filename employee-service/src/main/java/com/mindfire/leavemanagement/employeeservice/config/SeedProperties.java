package com.mindfire.leavemanagement.employeeservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.seed")
public record SeedProperties(String defaultPassword) {}
