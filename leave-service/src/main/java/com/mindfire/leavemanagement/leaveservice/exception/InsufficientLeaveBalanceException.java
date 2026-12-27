package com.mindfire.leavemanagement.leaveservice.exception;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;

public class InsufficientLeaveBalanceException extends BadRequestException {

    public InsufficientLeaveBalanceException(LeaveType leaveType, int availableDays, int requestedDays) {
        super("Insufficient %s leave balance: available %d day(s), requested %d day(s)"
                .formatted(leaveType, availableDays, requestedDays));
    }
}
