package com.mindfire.leavemanagement.leaveservice.client;

public interface EmployeeClient {

    /**
     * Calls the employee service with the caller's token. Throws ResourceNotFoundException for an unknown
     * employee and ServiceUnavailableException when the employee service is down or the circuit is open.
     */
    EmployeeSummary getEmployee(Long employeeId);
}
