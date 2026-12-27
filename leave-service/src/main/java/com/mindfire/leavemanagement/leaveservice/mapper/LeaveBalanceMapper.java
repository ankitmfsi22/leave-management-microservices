package com.mindfire.leavemanagement.leaveservice.mapper;

import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveBalanceResponse;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveBalance;
import org.springframework.stereotype.Component;

@Component
public class LeaveBalanceMapper {

    public LeaveBalanceResponse toResponse(LeaveBalance balance) {
        return new LeaveBalanceResponse(
                balance.getLeaveType(),
                balance.getLeaveYear(),
                balance.getAllocatedDays(),
                balance.getUsedDays(),
                balance.getRemainingDays());
    }
}
