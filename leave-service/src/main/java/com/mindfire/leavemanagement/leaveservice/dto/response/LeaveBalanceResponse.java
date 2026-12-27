package com.mindfire.leavemanagement.leaveservice.dto.response;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;

public record LeaveBalanceResponse(LeaveType leaveType, int year, int allocatedDays, int usedDays, int remainingDays) {}
