package com.mindfire.leavemanagement.leaveservice.security;

public final class AccessRules {

    public static final String ANY_ROLE = "hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')";
    public static final String MANAGER = "hasRole('MANAGER')";
    public static final String MANAGER_OR_ADMIN = "hasAnyRole('MANAGER', 'ADMIN')";
    public static final String ADMIN = "hasRole('ADMIN')";

    private AccessRules() {}
}
