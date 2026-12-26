package com.mindfire.leavemanagement.employeeservice.controller;

import com.mindfire.leavemanagement.employeeservice.dto.request.CreateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.request.EmployeeSearchCriteria;
import com.mindfire.leavemanagement.employeeservice.dto.request.UpdateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.employeeservice.security.AccessRules;
import com.mindfire.leavemanagement.employeeservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.employeeservice.security.CurrentUserProvider;
import com.mindfire.leavemanagement.employeeservice.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/employees")
@Tag(name = "Employees", description = "Employee management")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final CurrentUserProvider currentUserProvider;

    public EmployeeController(EmployeeService employeeService, CurrentUserProvider currentUserProvider) {
        this.employeeService = employeeService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "Create an employee (ADMIN)")
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse response = employeeService.createEmployee(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/me")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Get the logged-in employee's profile")
    public EmployeeResponse getMyProfile() {
        AuthenticatedUser currentUser = currentUserProvider.getCurrentUser();
        return employeeService.getEmployee(currentUser.id(), currentUser);
    }

    @GetMapping("/{id}")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Get an employee (ADMIN any, MANAGER own team, EMPLOYEE self)")
    public EmployeeResponse getEmployee(@PathVariable Long id) {
        return employeeService.getEmployee(id, currentUserProvider.getCurrentUser());
    }

    @GetMapping
    @PreAuthorize(AccessRules.MANAGER_OR_ADMIN)
    @Operation(summary = "Search employees with filters, pagination and sorting (ADMIN all, MANAGER own team)")
    public PageResponse<EmployeeResponse> searchEmployees(
            @ParameterObject @ModelAttribute EmployeeSearchCriteria criteria,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return employeeService.searchEmployees(criteria, currentUserProvider.getCurrentUser(), pageable);
    }

    @PutMapping("/{id}")
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "Update an employee (ADMIN)")
    public EmployeeResponse updateEmployee(@PathVariable Long id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return employeeService.updateEmployee(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "Deactivate an employee (soft delete, ADMIN)")
    public ResponseEntity<Void> deactivateEmployee(@PathVariable Long id) {
        employeeService.deactivateEmployee(id);
        return ResponseEntity.noContent().build();
    }
}
