package com.mindfire.leavemanagement.employeeservice.service;

import com.mindfire.leavemanagement.employeeservice.dto.request.DepartmentRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.DepartmentResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface DepartmentService {

    DepartmentResponse createDepartment(DepartmentRequest request);

    DepartmentResponse getDepartment(Long id);

    PageResponse<DepartmentResponse> getDepartments(Pageable pageable);

    DepartmentResponse updateDepartment(Long id, DepartmentRequest request);

    /**
     * Not allowed while employees are still in the department.
     */
    void deleteDepartment(Long id);
}
