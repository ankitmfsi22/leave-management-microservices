package com.mindfire.leavemanagement.leaveservice.service;

import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveBalanceResponse;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import java.util.List;

public interface LeaveBalanceService {

    /**
     * Creates CASUAL/SICK/EARNED rows for the year from app.leave.annual-quota. Skips if they exist.
     */
    void initializeBalances(Long employeeId, int year);

    List<LeaveBalanceResponse> getBalances(Long employeeId, AuthenticatedUser currentUser);
}
