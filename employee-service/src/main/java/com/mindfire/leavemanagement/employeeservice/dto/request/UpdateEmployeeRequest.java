package com.mindfire.leavemanagement.employeeservice.dto.request;

import com.mindfire.leavemanagement.employeeservice.constant.ValidationPatterns;
import com.mindfire.leavemanagement.employeeservice.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateEmployeeRequest(
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Email @Size(max = 150) String email,
        @Pattern(regexp = ValidationPatterns.PHONE, message = "must be 10 to 15 digits, optionally starting with +")
                String phone,
        @NotNull Role role,
        @NotNull @Positive Long departmentId,
        @Positive Long managerId) {}
