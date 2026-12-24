package com.mindfire.leavemanagement.employeeservice.tenant;

import jakarta.validation.constraints.NotEmpty;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.tenancy")
public record TenantProperties(@NotEmpty Set<String> tenants) {

    public boolean isKnown(String tenantId) {
        return tenantId != null && tenants.contains(tenantId);
    }
}
