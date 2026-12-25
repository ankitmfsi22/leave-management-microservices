package com.mindfire.leavemanagement.employeeservice.security;

public final class AccessRules {

    public static final String PUBLIC = "permitAll()";
    public static final String ANY_ROLE = "hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')";
    public static final String MANAGER_OR_ADMIN = "hasAnyRole('MANAGER', 'ADMIN')";
    public static final String ADMIN = "hasRole('ADMIN')";

    private AccessRules() {}
}
