package com.mindfire.leavemanagement.leaveservice.dto.response;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import java.time.Instant;
import java.time.LocalDate;

public record LeaveRequestResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        String employeeName,
        LeaveType leaveType,
        LocalDate startDate,
        LocalDate endDate,
        int totalDays,
        String reason,
        LeaveStatus status,
        Long reviewedById,
        String reviewedByName,
        String reviewerComment,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt) {}
