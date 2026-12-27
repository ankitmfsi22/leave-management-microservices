package com.mindfire.leavemanagement.leaveservice.service;

import com.mindfire.leavemanagement.leaveservice.dto.request.ApplyLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.request.LeaveSearchCriteria;
import com.mindfire.leavemanagement.leaveservice.dto.request.ReviewLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveRequestResponse;
import com.mindfire.leavemanagement.leaveservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import org.springframework.data.domain.Pageable;

public interface LeaveRequestService {

    /**
     * Weekends are not counted. Fails if dates overlap another pending/approved leave
     * or if the balance (after pending leaves) is not enough.
     */
    LeaveRequestResponse applyLeave(ApplyLeaveRequest request, AuthenticatedUser currentUser);

    /**
     * Status and balance are updated in one transaction. Email goes out after commit.
     */
    LeaveRequestResponse approveLeave(Long leaveId, ReviewLeaveRequest request, AuthenticatedUser reviewer);

    /**
     * Comment is mandatory so the employee knows the reason.
     */
    LeaveRequestResponse rejectLeave(Long leaveId, ReviewLeaveRequest request, AuthenticatedUser reviewer);

    LeaveRequestResponse cancelLeave(Long leaveId, AuthenticatedUser currentUser);

    LeaveRequestResponse getLeave(Long leaveId, AuthenticatedUser currentUser);

    PageResponse<LeaveRequestResponse> getMyLeaves(
            LeaveSearchCriteria criteria, AuthenticatedUser currentUser, Pageable pageable);

    PageResponse<LeaveRequestResponse> getTeamLeaves(
            LeaveSearchCriteria criteria, AuthenticatedUser manager, Pageable pageable);

    PageResponse<LeaveRequestResponse> getAllLeaves(LeaveSearchCriteria criteria, Pageable pageable);
}
