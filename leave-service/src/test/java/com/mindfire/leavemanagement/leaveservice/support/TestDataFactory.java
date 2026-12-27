package com.mindfire.leavemanagement.leaveservice.support;

import com.mindfire.leavemanagement.leaveservice.client.EmployeeSummary;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.enums.Role;
import java.time.LocalDate;
import org.springframework.test.util.ReflectionTestUtils;

public final class TestDataFactory {

    public static final LocalDate LEAVE_START = LocalDate.of(2026, 12, 7);
    public static final LocalDate LEAVE_END = LocalDate.of(2026, 12, 9);

    private TestDataFactory() {}

    public static EmployeeSummary employeeSummary(Long id, Role role, Long managerId) {
        return new EmployeeSummary(
                id, "EMP" + (1000 + id), "Name" + id, "user" + id + "@leave.dev", role, managerId, true);
    }

    public static LeaveRequest pendingLeave(Long id, Long employeeId, Long managerId) {
        LeaveRequest leaveRequest = new LeaveRequest(
                employeeId,
                "EMP" + (1000 + employeeId),
                "Name" + employeeId,
                "user" + employeeId + "@leave.dev",
                managerId,
                LeaveType.CASUAL,
                LEAVE_START,
                LEAVE_END,
                3,
                "Family function");
        ReflectionTestUtils.setField(leaveRequest, "id", id);
        return leaveRequest;
    }
}
