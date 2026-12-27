package com.mindfire.leavemanagement.leaveservice.config;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import jakarta.validation.constraints.NotEmpty;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.leave")
public record LeaveProperties(@NotEmpty Map<LeaveType, Integer> annualQuota) {

    public int quotaFor(LeaveType leaveType) {
        return annualQuota.getOrDefault(leaveType, 0);
    }
}
