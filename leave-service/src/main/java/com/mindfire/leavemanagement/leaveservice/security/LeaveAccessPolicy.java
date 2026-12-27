package com.mindfire.leavemanagement.leaveservice.security;

import com.mindfire.leavemanagement.leaveservice.client.EmployeeSummary;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.exception.ForbiddenOperationException;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class LeaveAccessPolicy {

    public void checkCanView(AuthenticatedUser user, LeaveRequest leaveRequest) {
        boolean allowed = user.isAdmin() || leaveRequest.belongsTo(user.id()) || leaveRequest.isManagedBy(user.id());
        if (!allowed) {
            throw new ForbiddenOperationException("You are not allowed to access this leave request");
        }
    }

    public void checkCanViewEmployee(AuthenticatedUser user, EmployeeSummary employee) {
        boolean allowed =
                user.isAdmin() || user.isSelf(employee.id()) || Objects.equals(employee.managerId(), user.id());
        if (!allowed) {
            throw new ForbiddenOperationException("You are not allowed to access this employee's data");
        }
    }

    /**
     * Employee's current manager or an admin can review. Nobody can review their own leave.
     */
    public void checkCanReview(AuthenticatedUser reviewer, EmployeeSummary applicant) {
        if (reviewer.isSelf(applicant.id())) {
            throw new ForbiddenOperationException("You cannot review your own leave request");
        }
        if (!reviewer.isAdmin() && !Objects.equals(applicant.managerId(), reviewer.id())) {
            throw new ForbiddenOperationException("Only the employee's manager or an admin can review this leave");
        }
    }
}
