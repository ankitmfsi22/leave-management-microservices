package com.mindfire.leavemanagement.leaveservice.exception;

public class InvalidTenantException extends BadRequestException {

    public InvalidTenantException() {
        super("Missing or unknown tenant");
    }
}
