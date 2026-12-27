package com.mindfire.leavemanagement.employeeservice.service;

import com.mindfire.leavemanagement.employeeservice.dto.request.CreateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.request.EmployeeSearchCriteria;
import com.mindfire.leavemanagement.employeeservice.dto.request.UpdateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeSummaryResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.employeeservice.security.AuthenticatedUser;
import org.springframework.data.domain.Pageable;

/**
 * Employee CRUD. Delete is a soft delete (status INACTIVE) so leave history stays.
 */
public interface EmployeeService {

    EmployeeResponse createEmployee(CreateEmployeeRequest request);

    EmployeeResponse getEmployee(Long id, AuthenticatedUser currentUser);

    /**
     * Small view of an employee for other services. No ownership check, the caller must be in the same tenant.
     */
    EmployeeSummaryResponse getEmployeeSummary(Long id);

    /**
     * Admin gets everyone, a manager only gets their own team.
     */
    PageResponse<EmployeeResponse> searchEmployees(
            EmployeeSearchCriteria criteria, AuthenticatedUser currentUser, Pageable pageable);

    EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request);

    void deactivateEmployee(Long id);
}
