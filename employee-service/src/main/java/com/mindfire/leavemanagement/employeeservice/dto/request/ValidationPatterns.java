package com.mindfire.leavemanagement.employeeservice.dto.request;

public final class ValidationPatterns {

    public static final String EMPLOYEE_CODE = "^EMP\\d{4,6}$";
    public static final String PHONE = "^\\+?\\d{10,15}$";
    public static final String STRONG_PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$";
    public static final String STRONG_PASSWORD_MESSAGE =
            "must be 8 to 64 characters with upper case, lower case, digit and special character";

    private ValidationPatterns() {}
}
