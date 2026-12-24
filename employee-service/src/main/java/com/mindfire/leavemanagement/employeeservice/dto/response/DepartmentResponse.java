package com.mindfire.leavemanagement.employeeservice.dto.response;

import java.time.Instant;

public record DepartmentResponse(Long id, String name, String description, Instant createdAt, Instant updatedAt) {}
