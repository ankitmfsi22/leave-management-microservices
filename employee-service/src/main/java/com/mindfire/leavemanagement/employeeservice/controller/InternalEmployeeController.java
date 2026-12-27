package com.mindfire.leavemanagement.employeeservice.controller;

import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeSummaryResponse;
import com.mindfire.leavemanagement.employeeservice.security.AccessRules;
import com.mindfire.leavemanagement.employeeservice.service.EmployeeService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Called by other services, not routed by the API gateway.
 */
@Hidden
@RestController
@RequestMapping("/internal/employees")
public class InternalEmployeeController {

    private final EmployeeService employeeService;

    public InternalEmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/{id}")
    @PreAuthorize(AccessRules.ANY_ROLE)
    public EmployeeSummaryResponse getEmployeeSummary(@PathVariable Long id) {
        return employeeService.getEmployeeSummary(id);
    }
}
