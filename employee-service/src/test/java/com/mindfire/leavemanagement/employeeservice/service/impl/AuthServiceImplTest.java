package com.mindfire.leavemanagement.employeeservice.service.impl;

import static com.mindfire.leavemanagement.employeeservice.support.TestDataFactory.department;
import static com.mindfire.leavemanagement.employeeservice.support.TestDataFactory.employee;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mindfire.leavemanagement.employeeservice.dto.request.LoginRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.LoginResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.enums.Role;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import com.mindfire.leavemanagement.employeeservice.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private Employee admin;

    @BeforeEach
    void setUp() {
        admin = employee(1L, Role.ADMIN, department(1L, "Human Resources"), null);
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        when(employeeRepository.findByEmailIgnoreCase("user1@leave.dev")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("Welcome@123", "hash")).thenReturn(true);
        when(jwtService.generateToken(admin)).thenReturn("token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        LoginResponse response = authService.login(new LoginRequest(" User1@Leave.dev ", "Welcome@123"));

        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void loginRejectsWrongPassword() {
        when(employeeRepository.findByEmailIgnoreCase("user1@leave.dev")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user1@leave.dev", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void loginRejectsInactiveEmployeeWithoutCheckingPassword() {
        admin.deactivate();
        when(employeeRepository.findByEmailIgnoreCase("user1@leave.dev")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> authService.login(new LoginRequest("user1@leave.dev", "Welcome@123")))
                .isInstanceOf(BadCredentialsException.class);
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(employeeRepository.findByEmailIgnoreCase("nobody@leave.dev")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@leave.dev", "Welcome@123")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
