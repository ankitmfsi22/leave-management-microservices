package com.mindfire.leavemanagement.employeeservice.support;

import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.enums.Role;
import java.time.LocalDate;
import org.springframework.test.util.ReflectionTestUtils;

public final class TestDataFactory {

    private TestDataFactory() {}

    public static Department department(Long id, String name) {
        Department department = new Department(name, null);
        ReflectionTestUtils.setField(department, "id", id);
        return department;
    }

    public static Employee employee(Long id, Role role, Department department, Employee manager) {
        Employee employee = new Employee(
                "EMP" + (1000 + id),
                "First" + id,
                "Last",
                "user" + id + "@leave.dev",
                "hash",
                role,
                LocalDate.of(2024, 1, 1),
                department);
        employee.setManager(manager);
        ReflectionTestUtils.setField(employee, "id", id);
        return employee;
    }
}
