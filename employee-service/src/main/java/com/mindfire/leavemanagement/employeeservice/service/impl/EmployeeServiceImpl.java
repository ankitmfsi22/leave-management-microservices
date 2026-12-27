package com.mindfire.leavemanagement.employeeservice.service.impl;

import com.mindfire.leavemanagement.employeeservice.dto.request.CreateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.request.EmployeeSearchCriteria;
import com.mindfire.leavemanagement.employeeservice.dto.request.UpdateEmployeeRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.EmployeeSummaryResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.enums.Role;
import com.mindfire.leavemanagement.employeeservice.exception.BadRequestException;
import com.mindfire.leavemanagement.employeeservice.exception.DuplicateResourceException;
import com.mindfire.leavemanagement.employeeservice.exception.ResourceNotFoundException;
import com.mindfire.leavemanagement.employeeservice.mapper.EmployeeMapper;
import com.mindfire.leavemanagement.employeeservice.repository.DepartmentRepository;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import com.mindfire.leavemanagement.employeeservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.employeeservice.security.EmployeeAccessPolicy;
import com.mindfire.leavemanagement.employeeservice.service.EmployeeService;
import com.mindfire.leavemanagement.employeeservice.service.specification.EmployeeSpecifications;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmployeeServiceImpl implements EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeServiceImpl.class);
    private static final String RESOURCE = "Employee";
    private static final Set<Role> MANAGER_ROLES = EnumSet.of(Role.MANAGER, Role.ADMIN);

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeAccessPolicy employeeAccessPolicy;

    public EmployeeServiceImpl(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            EmployeeMapper employeeMapper,
            PasswordEncoder passwordEncoder,
            EmployeeAccessPolicy employeeAccessPolicy) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.employeeMapper = employeeMapper;
        this.passwordEncoder = passwordEncoder;
        this.employeeAccessPolicy = employeeAccessPolicy;
    }

    @Override
    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        String email = EmployeeMapper.normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(RESOURCE, "email", email);
        }
        if (employeeRepository.existsByEmployeeCode(request.employeeCode())) {
            throw new DuplicateResourceException(RESOURCE, "employeeCode", request.employeeCode());
        }
        Department department = findDepartment(request.departmentId());
        Employee manager = findManager(request.managerId());

        Employee employee = employeeMapper.toEntity(
                request, email, passwordEncoder.encode(request.password()), department, manager);
        Employee saved = employeeRepository.save(employee);

        log.info("Created employee id={} code={} role={}", saved.getId(), saved.getEmployeeCode(), saved.getRole());
        return employeeMapper.toResponse(saved);
    }

    @Override
    public EmployeeResponse getEmployee(Long id, AuthenticatedUser currentUser) {
        Employee employee = findEmployee(id);
        employeeAccessPolicy.checkCanView(currentUser, employee);
        return employeeMapper.toResponse(employee);
    }

    @Override
    public EmployeeSummaryResponse getEmployeeSummary(Long id) {
        return employeeRepository
                .findById(id)
                .map(employeeMapper::toSummary)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    @Override
    public PageResponse<EmployeeResponse> searchEmployees(
            EmployeeSearchCriteria criteria, AuthenticatedUser currentUser, Pageable pageable) {
        EmployeeSearchCriteria scopedCriteria =
                currentUser.isAdmin() ? criteria : criteria.forManager(currentUser.id());
        return PageResponse.from(employeeRepository
                .findAll(EmployeeSpecifications.matching(scopedCriteria), pageable)
                .map(employeeMapper::toResponse));
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        Employee employee = findEmployee(id);
        String email = EmployeeMapper.normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateResourceException(RESOURCE, "email", email);
        }
        if (Objects.equals(request.managerId(), id)) {
            throw new BadRequestException("An employee cannot be their own manager");
        }
        Department department = findDepartment(request.departmentId());
        Employee manager = findManager(request.managerId());

        employeeMapper.updateEntity(employee, request, email, department, manager);
        Employee saved = employeeRepository.saveAndFlush(employee);

        log.info("Updated employee id={}", id);
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deactivateEmployee(Long id) {
        Employee employee = findEmployee(id);
        if (!employee.isActive()) {
            return;
        }
        employee.deactivate();
        log.info("Deactivated employee id={}", id);
    }

    private Employee findEmployee(Long id) {
        return employeeRepository
                .findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    private Department findDepartment(Long departmentId) {
        return departmentRepository
                .findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
    }

    private Employee findManager(Long managerId) {
        if (managerId == null) {
            return null;
        }
        Employee manager = employeeRepository
                .findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager", managerId));
        if (!manager.isActive() || !MANAGER_ROLES.contains(manager.getRole())) {
            throw new BadRequestException("Manager must be an active employee with MANAGER or ADMIN role");
        }
        return manager;
    }
}
