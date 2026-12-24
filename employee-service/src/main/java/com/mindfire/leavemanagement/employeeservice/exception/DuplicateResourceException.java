package com.mindfire.leavemanagement.employeeservice.exception;

public class DuplicateResourceException extends ConflictException {

    public DuplicateResourceException(String resource, String field, Object value) {
        super("%s already exists with %s '%s'".formatted(resource, field, value));
    }
}
