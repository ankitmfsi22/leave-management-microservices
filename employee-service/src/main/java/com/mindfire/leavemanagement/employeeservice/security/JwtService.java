package com.mindfire.leavemanagement.employeeservice.security;

import com.mindfire.leavemanagement.employeeservice.entity.Employee;

public interface JwtService {

    String generateToken(Employee employee);

    long getExpirationSeconds();
}
