package com.mindfire.leavemanagement.leaveservice.controller;

import com.mindfire.leavemanagement.leaveservice.dto.request.ApplyLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.request.LeaveSearchCriteria;
import com.mindfire.leavemanagement.leaveservice.dto.request.ReviewLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveRequestResponse;
import com.mindfire.leavemanagement.leaveservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.leaveservice.security.AccessRules;
import com.mindfire.leavemanagement.leaveservice.security.CurrentUserProvider;
import com.mindfire.leavemanagement.leaveservice.service.LeaveRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/leaves")
@Tag(name = "Leave Requests", description = "Apply, review and track leave requests")
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;
    private final CurrentUserProvider currentUserProvider;

    public LeaveRequestController(LeaveRequestService leaveRequestService, CurrentUserProvider currentUserProvider) {
        this.leaveRequestService = leaveRequestService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Apply for leave as the logged-in employee")
    public ResponseEntity<LeaveRequestResponse> applyLeave(@Valid @RequestBody ApplyLeaveRequest request) {
        LeaveRequestResponse response = leaveRequestService.applyLeave(request, currentUserProvider.getCurrentUser());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/me")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "List the logged-in employee's leave requests")
    public PageResponse<LeaveRequestResponse> getMyLeaves(
            @ParameterObject @ModelAttribute LeaveSearchCriteria criteria,
            @ParameterObject @PageableDefault(size = 20, sort = "startDate", direction = Sort.Direction.DESC)
                    Pageable pageable) {
        return leaveRequestService.getMyLeaves(criteria, currentUserProvider.getCurrentUser(), pageable);
    }

    @GetMapping("/team")
    @PreAuthorize(AccessRules.MANAGER)
    @Operation(summary = "List leave requests of the manager's team (MANAGER)")
    public PageResponse<LeaveRequestResponse> getTeamLeaves(
            @ParameterObject @ModelAttribute LeaveSearchCriteria criteria,
            @ParameterObject @PageableDefault(size = 20, sort = "startDate", direction = Sort.Direction.DESC)
                    Pageable pageable) {
        return leaveRequestService.getTeamLeaves(criteria, currentUserProvider.getCurrentUser(), pageable);
    }

    @GetMapping
    @PreAuthorize(AccessRules.ADMIN)
    @Operation(summary = "List all leave requests with filters (ADMIN)")
    public PageResponse<LeaveRequestResponse> getAllLeaves(
            @ParameterObject @ModelAttribute LeaveSearchCriteria criteria,
            @ParameterObject @PageableDefault(size = 20, sort = "startDate", direction = Sort.Direction.DESC)
                    Pageable pageable) {
        return leaveRequestService.getAllLeaves(criteria, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Get a leave request (owner, owner's manager or ADMIN)")
    public LeaveRequestResponse getLeave(@PathVariable Long id) {
        return leaveRequestService.getLeave(id, currentUserProvider.getCurrentUser());
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize(AccessRules.MANAGER_OR_ADMIN)
    @Operation(summary = "Approve a pending leave request (employee's MANAGER or ADMIN)")
    public LeaveRequestResponse approveLeave(
            @PathVariable Long id, @Valid @RequestBody(required = false) ReviewLeaveRequest request) {
        return leaveRequestService.approveLeave(id, request, currentUserProvider.getCurrentUser());
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize(AccessRules.MANAGER_OR_ADMIN)
    @Operation(summary = "Reject a pending leave request with a comment (employee's MANAGER or ADMIN)")
    public LeaveRequestResponse rejectLeave(@PathVariable Long id, @Valid @RequestBody ReviewLeaveRequest request) {
        return leaveRequestService.rejectLeave(id, request, currentUserProvider.getCurrentUser());
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Cancel your own pending leave request")
    public LeaveRequestResponse cancelLeave(@PathVariable Long id) {
        return leaveRequestService.cancelLeave(id, currentUserProvider.getCurrentUser());
    }
}
