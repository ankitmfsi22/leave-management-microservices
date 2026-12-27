package com.mindfire.leavemanagement.employeeservice.service.impl;

import static com.mindfire.leavemanagement.employeeservice.support.TestDataFactory.department;
import static com.mindfire.leavemanagement.employeeservice.support.TestDataFactory.employee;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mindfire.leavemanagement.employeeservice.dto.request.CreateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeSummaryResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.enums.EmployeeStatus;
import com.mindfire.leavemanagement.employeeservice.enums.Role;
import com.mindfire.leavemanagement.employeeservice.exception.BadRequestException;
import com.mindfire.leavemanagement.employeeservice.exception.DuplicateResourceException;
import com.mindfire.leavemanagement.employeeservice.exception.ForbiddenOperationException;
import com.mindfire.leavemanagement.employeeservice.exception.ResourceNotFoundException;
import com.mindfire.leavemanagement.employeeservice.mapper.EmployeeMapper;
import com.mindfire.leavemanagement.employeeservice.repository.DepartmentRepository;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import com.mindfire.leavemanagement.employeeservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.employeeservice.security.EmployeeAccessPolicy;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    private static final String TENANT = "mindfire";

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    private EmployeeMapper employeeMapper = new EmployeeMapper();

    @Spy
    private EmployeeAccessPolicy employeeAccessPolicy = new EmployeeAccessPolicy();

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private Department engineering;
    private Employee manager;

    @BeforeEach
    void setUp() {
        engineering = department(1L, "Engineering");
        manager = employee(2L, Role.MANAGER, engineering, null);
    }

    @Test
    void createEmployeeEncodesPasswordAndNormalizesEmail() {
        when(employeeRepository.existsByEmailIgnoreCase("amit@leave.dev")).thenReturn(false);
        when(employeeRepository.existsByEmployeeCode("EMP2001")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(engineering));
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(manager));
        when(passwordEncoder.encode("Welcome@123")).thenReturn("encoded");
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 20L);
            return saved;
        });

        EmployeeResponse response = employeeService.createEmployee(createRequest(" Amit@Leave.dev ", 2L));

        assertThat(response.id()).isEqualTo(20L);
        assertThat(response.email()).isEqualTo("amit@leave.dev");
        assertThat(response.managerId()).isEqualTo(2L);
        verify(passwordEncoder).encode("Welcome@123");
    }

    @Test
    void createEmployeeRejectsDuplicateEmail() {
        when(employeeRepository.existsByEmailIgnoreCase("amit@leave.dev")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.createEmployee(createRequest("amit@leave.dev", 2L)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void createEmployeeRejectsManagerWithoutManagerRole() {
        Employee regularEmployee = employee(5L, Role.EMPLOYEE, engineering, manager);
        when(employeeRepository.existsByEmailIgnoreCase("amit@leave.dev")).thenReturn(false);
        when(employeeRepository.existsByEmployeeCode("EMP2001")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(engineering));
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(regularEmployee));

        assertThatThrownBy(() -> employeeService.createEmployee(createRequest("amit@leave.dev", 5L)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getEmployeeAllowsManagerOfThatEmployee() {
        Employee teamMember = employee(3L, Role.EMPLOYEE, engineering, manager);
        when(employeeRepository.findWithDetailsById(3L)).thenReturn(Optional.of(teamMember));

        EmployeeResponse response = employeeService.getEmployee(3L, new AuthenticatedUser(2L, Role.MANAGER, TENANT));

        assertThat(response.id()).isEqualTo(3L);
    }

    @Test
    void getEmployeeRejectsUnrelatedEmployee() {
        Employee teamMember = employee(3L, Role.EMPLOYEE, engineering, manager);
        when(employeeRepository.findWithDetailsById(3L)).thenReturn(Optional.of(teamMember));

        assertThatThrownBy(() -> employeeService.getEmployee(3L, new AuthenticatedUser(9L, Role.EMPLOYEE, TENANT)))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void getEmployeeSummaryReturnsManagerAndStatus() {
        Employee teamMember = employee(3L, Role.EMPLOYEE, engineering, manager);
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(teamMember));

        EmployeeSummaryResponse summary = employeeService.getEmployeeSummary(3L);

        assertThat(summary.managerId()).isEqualTo(2L);
        assertThat(summary.active()).isTrue();
    }

    @Test
    void getEmployeeSummaryFailsForUnknownEmployee() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeSummary(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deactivateEmployeeMarksEmployeeInactive() {
        Employee teamMember = employee(3L, Role.EMPLOYEE, engineering, manager);
        when(employeeRepository.findWithDetailsById(3L)).thenReturn(Optional.of(teamMember));

        employeeService.deactivateEmployee(3L);

        assertThat(teamMember.getStatus()).isEqualTo(EmployeeStatus.INACTIVE);
    }

    private CreateEmployeeRequest createRequest(String email, Long managerId) {
        return new CreateEmployeeRequest(
                "EMP2001",
                "Amit",
                "Kumar",
                email,
                "Welcome@123",
                null,
                Role.EMPLOYEE,
                LocalDate.of(2025, 1, 1),
                1L,
                managerId);
    }
}
