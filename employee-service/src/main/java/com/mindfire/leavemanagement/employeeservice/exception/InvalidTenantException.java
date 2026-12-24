package com.mindfire.leavemanagement.employeeservice.exception;

public class InvalidTenantException extends BadRequestException {

    public InvalidTenantException() {
        super("Missing or unknown tenant");
    }
}
