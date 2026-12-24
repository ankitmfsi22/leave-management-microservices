package com.mindfire.leavemanagement.employeeservice.dto.request;

import com.mindfire.leavemanagement.employeeservice.enums.EmployeeStatus;
import com.mindfire.leavemanagement.employeeservice.enums.Role;

public record EmployeeSearchCriteria(
        Long departmentId, Long managerId, Role role, EmployeeStatus status, String search) {

    public EmployeeSearchCriteria forManager(Long id) {
        return new EmployeeSearchCriteria(departmentId, id, role, status, search);
    }
}
