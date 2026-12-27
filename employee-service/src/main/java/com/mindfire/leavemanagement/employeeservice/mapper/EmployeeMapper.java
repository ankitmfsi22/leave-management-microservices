package com.mindfire.leavemanagement.employeeservice.mapper;

import com.mindfire.leavemanagement.employeeservice.dto.request.CreateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.request.UpdateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeSummaryResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public Employee toEntity(
            CreateEmployeeRequest request,
            String normalizedEmail,
            String passwordHash,
            Department department,
            Employee manager) {
        Employee employee = new Employee(
                request.employeeCode(),
                request.firstName().trim(),
                request.lastName().trim(),
                normalizedEmail,
                passwordHash,
                request.role(),
                request.joiningDate(),
                department);
        employee.setPhone(request.phone());
        employee.setManager(manager);
        return employee;
    }

    public void updateEntity(
            Employee employee,
            UpdateEmployeeRequest request,
            String normalizedEmail,
            Department department,
            Employee manager) {
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(normalizedEmail);
        employee.setPhone(request.phone());
        employee.setRole(request.role());
        employee.setDepartment(department);
        employee.setManager(manager);
    }

    public EmployeeResponse toResponse(Employee employee) {
        Department department = employee.getDepartment();
        Employee manager = employee.getManager();
        return new EmployeeResponse(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getRole(),
                employee.getStatus(),
                employee.getJoiningDate(),
                department.getId(),
                department.getName(),
                manager != null ? manager.getId() : null,
                manager != null ? manager.getFullName() : null,
                employee.getCreatedAt(),
                employee.getUpdatedAt());
    }

    public EmployeeSummaryResponse toSummary(Employee employee) {
        Employee manager = employee.getManager();
        return new EmployeeSummaryResponse(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getRole(),
                manager != null ? manager.getId() : null,
                employee.isActive());
    }
}
