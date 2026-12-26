package com.mindfire.leavemanagement.employeeservice.controller;

import com.mindfire.leavemanagement.employeeservice.dto.request.LoginRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.LoginResponse;
import com.mindfire.leavemanagement.employeeservice.security.AccessRules;
import com.mindfire.leavemanagement.employeeservice.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login and JWT token issuing")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @PreAuthorize(AccessRules.PUBLIC)
    @SecurityRequirements
    @Operation(summary = "Login with email and password and receive a JWT access token")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
