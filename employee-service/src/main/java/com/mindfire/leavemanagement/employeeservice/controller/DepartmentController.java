package com.mindfire.leavemanagement.employeeservice.controller;

import com.mindfire.leavemanagement.employeeservice.dto.request.DepartmentRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.DepartmentResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.employeeservice.security.AccessRules;
import com.mindfire.leavemanagement.employeeservice.service.DepartmentService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/departments")
@Tag(name = "Departments", description = "Department management")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "Create a department (ADMIN)")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        DepartmentResponse response = departmentService.createDepartment(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Get a department by id")
    public DepartmentResponse getDepartment(@PathVariable Long id) {
        return departmentService.getDepartment(id);
    }

    @GetMapping
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "List departments with pagination and sorting")
    public PageResponse<DepartmentResponse> getDepartments(
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return departmentService.getDepartments(pageable);
    }

    @PutMapping("/{id}")
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "Update a department (ADMIN)")
    public DepartmentResponse updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return departmentService.updateDepartment(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "Delete a department without employees (ADMIN)")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
