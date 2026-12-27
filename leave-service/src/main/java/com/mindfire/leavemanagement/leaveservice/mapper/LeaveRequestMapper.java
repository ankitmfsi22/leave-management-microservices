package com.mindfire.leavemanagement.leaveservice.mapper;

import com.mindfire.leavemanagement.leaveservice.client.EmployeeSummary;
import com.mindfire.leavemanagement.leaveservice.dto.request.ApplyLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveRequestResponse;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import org.springframework.stereotype.Component;

@Component
public class LeaveRequestMapper {

    public LeaveRequest toEntity(ApplyLeaveRequest request, EmployeeSummary employee, int totalDays) {
        return new LeaveRequest(
                employee.id(),
                employee.employeeCode(),
                employee.fullName(),
                employee.email(),
                employee.managerId(),
                request.leaveType(),
                request.startDate(),
                request.endDate(),
                totalDays,
                request.reason().trim());
    }

    public LeaveRequestResponse toResponse(LeaveRequest leaveRequest) {
        return new LeaveRequestResponse(
                leaveRequest.getId(),
                leaveRequest.getEmployeeId(),
                leaveRequest.getEmployeeCode(),
                leaveRequest.getEmployeeName(),
                leaveRequest.getLeaveType(),
                leaveRequest.getStartDate(),
                leaveRequest.getEndDate(),
                leaveRequest.getTotalDays(),
                leaveRequest.getReason(),
                leaveRequest.getStatus(),
                leaveRequest.getReviewedById(),
                leaveRequest.getReviewedByName(),
                leaveRequest.getReviewerComment(),
                leaveRequest.getReviewedAt(),
                leaveRequest.getCreatedAt(),
                leaveRequest.getUpdatedAt());
    }
}
