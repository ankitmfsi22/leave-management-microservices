package com.mindfire.leavemanagement.employeeservice.service.impl;

import com.mindfire.leavemanagement.employeeservice.dto.request.LoginRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.LoginResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.mapper.EmployeeMapper;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import com.mindfire.leavemanagement.employeeservice.security.JwtService;
import com.mindfire.leavemanagement.employeeservice.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final String TOKEN_TYPE = "Bearer";

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(
            EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        Employee employee = employeeRepository
                .findByEmailIgnoreCase(EmployeeMapper.normalizeEmail(request.email()))
                .filter(Employee::isActive)
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        log.info("Login successful for employee id={}", employee.getId());
        return new LoginResponse(
                jwtService.generateToken(employee),
                TOKEN_TYPE,
                jwtService.getExpirationSeconds(),
                employee.getId(),
                employee.getFullName(),
                employee.getRole());
    }
}
