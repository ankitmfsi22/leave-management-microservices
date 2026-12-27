package com.mindfire.leavemanagement.employeeservice.dto.response;

import com.mindfire.leavemanagement.employeeservice.enums.Role;

public record EmployeeSummaryResponse(
        Long id, String employeeCode, String fullName, String email, Role role, Long managerId, boolean active) {}
