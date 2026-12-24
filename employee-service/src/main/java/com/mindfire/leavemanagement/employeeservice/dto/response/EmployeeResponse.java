package com.mindfire.leavemanagement.employeeservice.dto.response;

import com.mindfire.leavemanagement.employeeservice.entity.EmployeeStatus;
import com.mindfire.leavemanagement.employeeservice.entity.Role;
import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(
        Long id,
        String employeeCode,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String phone,
        Role role,
        EmployeeStatus status,
        LocalDate joiningDate,
        Long departmentId,
        String departmentName,
        Long managerId,
        String managerName,
        Instant createdAt,
        Instant updatedAt) {}
