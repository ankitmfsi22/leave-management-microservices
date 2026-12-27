package com.mindfire.leavemanagement.leaveservice.notification;

import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import java.time.LocalDate;

public record LeaveDecisionEvent(
        Long leaveId,
        String employeeEmail,
        String employeeName,
        LeaveType leaveType,
        LocalDate startDate,
        LocalDate endDate,
        int totalDays,
        LeaveStatus status,
        String reviewerName,
        String reviewerComment) {

    public static LeaveDecisionEvent from(LeaveRequest leaveRequest, String employeeEmail) {
        return new LeaveDecisionEvent(
                leaveRequest.getId(),
                employeeEmail,
                leaveRequest.getEmployeeName(),
                leaveRequest.getLeaveType(),
                leaveRequest.getStartDate(),
                leaveRequest.getEndDate(),
                leaveRequest.getTotalDays(),
                leaveRequest.getStatus(),
                leaveRequest.getReviewedByName(),
                leaveRequest.getReviewerComment());
    }
}
