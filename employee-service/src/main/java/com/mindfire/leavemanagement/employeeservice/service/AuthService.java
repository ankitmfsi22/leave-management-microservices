package com.mindfire.leavemanagement.employeeservice.service;

import com.mindfire.leavemanagement.employeeservice.dto.request.LoginRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
