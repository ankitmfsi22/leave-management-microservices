package com.mindfire.leavemanagement.leaveservice.service.specification;

import com.mindfire.leavemanagement.leaveservice.dto.request.LeaveSearchCriteria;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class LeaveRequestSpecifications {

    private LeaveRequestSpecifications() {}

    public static Specification<LeaveRequest> matching(LeaveSearchCriteria criteria) {
        List<Specification<LeaveRequest>> specifications = new ArrayList<>();
        if (criteria.employeeId() != null) {
            specifications.add(belongsToEmployee(criteria.employeeId()));
        }
        if (criteria.status() != null) {
            specifications.add(hasStatus(criteria.status()));
        }
        if (criteria.leaveType() != null) {
            specifications.add(hasLeaveType(criteria.leaveType()));
        }
        if (criteria.from() != null) {
            specifications.add(endsOnOrAfter(criteria.from()));
        }
        if (criteria.to() != null) {
            specifications.add(startsOnOrBefore(criteria.to()));
        }
        return Specification.allOf(specifications);
    }

    public static Specification<LeaveRequest> ofTeam(Long managerId) {
        return (root, query, builder) -> builder.equal(root.get("managerId"), managerId);
    }

    private static Specification<LeaveRequest> belongsToEmployee(Long employeeId) {
        return (root, query, builder) -> builder.equal(root.get("employeeId"), employeeId);
    }

    private static Specification<LeaveRequest> hasStatus(LeaveStatus status) {
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    private static Specification<LeaveRequest> hasLeaveType(LeaveType leaveType) {
        return (root, query, builder) -> builder.equal(root.get("leaveType"), leaveType);
    }

    private static Specification<LeaveRequest> endsOnOrAfter(LocalDate date) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("endDate"), date);
    }

    private static Specification<LeaveRequest> startsOnOrBefore(LocalDate date) {
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.get("startDate"), date);
    }
}
