package com.mindfire.leavemanagement.leaveservice.controller;

import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveBalanceResponse;
import com.mindfire.leavemanagement.leaveservice.security.AccessRules;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.leaveservice.security.CurrentUserProvider;
import com.mindfire.leavemanagement.leaveservice.service.LeaveBalanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/leave-balances")
@Tag(name = "Leave Balances", description = "Yearly leave balances per leave type")
public class LeaveBalanceController {

    private final LeaveBalanceService leaveBalanceService;
    private final CurrentUserProvider currentUserProvider;

    public LeaveBalanceController(LeaveBalanceService leaveBalanceService, CurrentUserProvider currentUserProvider) {
        this.leaveBalanceService = leaveBalanceService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/me")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Get the logged-in employee's leave balances for the current year")
    public List<LeaveBalanceResponse> getMyBalances() {
        AuthenticatedUser currentUser = currentUserProvider.getCurrentUser();
        return leaveBalanceService.getBalances(currentUser.id(), currentUser);
    }

    @GetMapping("/employees/{employeeId}")
    @PreAuthorize(AccessRules.ANY_ROLE)
    @Operation(summary = "Get an employee's leave balances (self, their MANAGER or ADMIN)")
    public List<LeaveBalanceResponse> getEmployeeBalances(@PathVariable Long employeeId) {
        return leaveBalanceService.getBalances(employeeId, currentUserProvider.getCurrentUser());
    }
}
