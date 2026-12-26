package com.mindfire.leavemanagement.employeeservice.dto.response;

import com.mindfire.leavemanagement.employeeservice.enums.Role;

public record LoginResponse(
        String accessToken, String tokenType, long expiresInSeconds, Long employeeId, String fullName, Role role) {}
