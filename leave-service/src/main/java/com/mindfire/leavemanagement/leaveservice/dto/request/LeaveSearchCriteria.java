package com.mindfire.leavemanagement.leaveservice.dto.request;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public record LeaveSearchCriteria(
        Long employeeId,
        LeaveStatus status,
        LeaveType leaveType,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

    public LeaveSearchCriteria forEmployee(Long id) {
        return new LeaveSearchCriteria(id, status, leaveType, from, to);
    }
}
