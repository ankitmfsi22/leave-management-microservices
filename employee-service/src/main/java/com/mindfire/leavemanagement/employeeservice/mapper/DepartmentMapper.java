package com.mindfire.leavemanagement.employeeservice.mapper;

import com.mindfire.leavemanagement.employeeservice.dto.request.DepartmentRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.DepartmentResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public Department toEntity(DepartmentRequest request) {
        return new Department(request.name().trim(), request.description());
    }

    public void updateEntity(Department department, DepartmentRequest request) {
        department.setName(request.name().trim());
        department.setDescription(request.description());
    }

    public DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getDescription(),
                department.getCreatedAt(),
                department.getUpdatedAt());
    }
}
