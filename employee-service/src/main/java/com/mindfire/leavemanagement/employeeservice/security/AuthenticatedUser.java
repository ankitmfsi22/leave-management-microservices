package com.mindfire.leavemanagement.employeeservice.security;

import com.mindfire.leavemanagement.employeeservice.enums.Role;
import java.util.Objects;

public record AuthenticatedUser(Long id, Role role, String tenantId) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isSelf(Long employeeId) {
        return Objects.equals(id, employeeId);
    }
}
