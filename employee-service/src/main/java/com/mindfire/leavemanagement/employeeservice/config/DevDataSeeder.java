package com.mindfire.leavemanagement.employeeservice.config;

import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.enums.Role;
import com.mindfire.leavemanagement.employeeservice.repository.DepartmentRepository;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import com.mindfire.leavemanagement.employeeservice.tenant.TenantContext;
import com.mindfire.leavemanagement.employeeservice.tenant.TenantProperties;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sample data for local testing. Each tenant is seeded in its own transaction because
 * Hibernate fixes the tenant when the session opens.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final SeedProperties seedProperties;
    private final TenantProperties tenantProperties;
    private final TransactionTemplate transactionTemplate;

    public DevDataSeeder(
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder,
            SeedProperties seedProperties,
            TenantProperties tenantProperties,
            PlatformTransactionManager transactionManager) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedProperties = seedProperties;
        this.tenantProperties = tenantProperties;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) {
        String passwordHash = passwordEncoder.encode(seedProperties.defaultPassword());
        tenantProperties.tenants().forEach(tenantId -> seedTenant(tenantId, passwordHash));
    }

    private void seedTenant(String tenantId, String passwordHash) {
        TenantContext.setTenantId(tenantId);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                if (employeeRepository.count() > 0) {
                    return;
                }
                Department engineering = new Department("Engineering", "Product engineering team");
                Department humanResources = new Department("Human Resources", "People operations");
                departmentRepository.saveAll(List.of(engineering, humanResources));

                Employee admin = employee(
                        "EMP1001",
                        "System",
                        "Admin",
                        "admin@leave.dev",
                        Role.ADMIN,
                        humanResources,
                        null,
                        passwordHash);
                Employee manager = employee(
                        "EMP1002",
                        "Priya",
                        "Sharma",
                        "manager@leave.dev",
                        Role.MANAGER,
                        engineering,
                        admin,
                        passwordHash);
                Employee rahul = employee(
                        "EMP1003",
                        "Rahul",
                        "Verma",
                        "rahul@leave.dev",
                        Role.EMPLOYEE,
                        engineering,
                        manager,
                        passwordHash);
                Employee neha = employee(
                        "EMP1004",
                        "Neha",
                        "Gupta",
                        "neha@leave.dev",
                        Role.EMPLOYEE,
                        engineering,
                        manager,
                        passwordHash);
                employeeRepository.saveAll(List.of(admin, manager, rahul, neha));

                log.info("Seeded tenant {} with 2 departments and 4 employees", tenantId);
            });
        } finally {
            TenantContext.clear();
        }
    }

    private static Employee employee(
            String code,
            String firstName,
            String lastName,
            String email,
            Role role,
            Department department,
            Employee manager,
            String passwordHash) {
        Employee employee = new Employee(
                code, firstName, lastName, email, passwordHash, role, LocalDate.of(2024, 1, 1), department);
        employee.setManager(manager);
        return employee;
    }
}
