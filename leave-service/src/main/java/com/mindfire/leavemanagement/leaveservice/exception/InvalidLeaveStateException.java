package com.mindfire.leavemanagement.leaveservice.exception;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;

public class InvalidLeaveStateException extends ConflictException {

    public InvalidLeaveStateException(Long leaveId, LeaveStatus currentStatus, String action) {
        super("Leave request %d cannot be %s because it is already %s".formatted(leaveId, action, currentStatus));
    }
}
