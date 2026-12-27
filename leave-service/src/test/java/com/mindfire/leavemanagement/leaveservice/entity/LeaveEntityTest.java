package com.mindfire.leavemanagement.leaveservice.entity;

import static com.mindfire.leavemanagement.leaveservice.support.TestDataFactory.pendingLeave;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.exception.InsufficientLeaveBalanceException;
import com.mindfire.leavemanagement.leaveservice.exception.InvalidLeaveStateException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LeaveEntityTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void approvedLeaveCannotBeCancelled() {
        LeaveRequest leaveRequest = pendingLeave(1L, 5L, 2L);
        leaveRequest.approve(2L, "Priya Sharma", null, NOW);

        assertThat(leaveRequest.getStatus()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(leaveRequest.getReviewedAt()).isEqualTo(NOW);
        assertThatThrownBy(leaveRequest::cancel).isInstanceOf(InvalidLeaveStateException.class);
    }

    @Test
    void balanceCannotGoBelowZero() {
        LeaveBalance balance = new LeaveBalance(5L, LeaveType.SICK, 2026, 2);

        assertThatThrownBy(() -> balance.consume(3)).isInstanceOf(InsufficientLeaveBalanceException.class);
        assertThat(balance.getUsedDays()).isZero();
    }
}
