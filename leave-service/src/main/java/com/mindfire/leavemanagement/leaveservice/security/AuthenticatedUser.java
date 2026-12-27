package com.mindfire.leavemanagement.leaveservice.security;

import com.mindfire.leavemanagement.leaveservice.enums.Role;
import java.util.Objects;

public record AuthenticatedUser(Long id, Role role, String tenantId) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isSelf(Long employeeId) {
        return Objects.equals(id, employeeId);
    }
}
