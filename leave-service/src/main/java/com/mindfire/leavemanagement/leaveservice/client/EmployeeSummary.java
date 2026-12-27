package com.mindfire.leavemanagement.leaveservice.client;

import com.mindfire.leavemanagement.leaveservice.enums.Role;

public record EmployeeSummary(
        Long id, String employeeCode, String fullName, String email, Role role, Long managerId, boolean active) {}
