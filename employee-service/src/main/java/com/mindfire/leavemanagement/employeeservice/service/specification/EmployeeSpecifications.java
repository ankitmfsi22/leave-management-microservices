package com.mindfire.leavemanagement.employeeservice.service.specification;

import com.mindfire.leavemanagement.employeeservice.dto.request.EmployeeSearchCriteria;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.entity.EmployeeStatus;
import com.mindfire.leavemanagement.employeeservice.entity.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {}

    public static Specification<Employee> matching(EmployeeSearchCriteria criteria) {
        List<Specification<Employee>> specifications = new ArrayList<>();
        if (criteria.departmentId() != null) {
            specifications.add(belongsToDepartment(criteria.departmentId()));
        }
        if (criteria.managerId() != null) {
            specifications.add(reportsTo(criteria.managerId()));
        }
        if (criteria.role() != null) {
            specifications.add(hasRole(criteria.role()));
        }
        if (criteria.status() != null) {
            specifications.add(hasStatus(criteria.status()));
        }
        if (criteria.search() != null && !criteria.search().isBlank()) {
            specifications.add(nameOrEmailContains(criteria.search()));
        }
        return Specification.allOf(specifications);
    }

    private static Specification<Employee> belongsToDepartment(Long departmentId) {
        return (root, query, builder) -> builder.equal(root.get("department").get("id"), departmentId);
    }

    private static Specification<Employee> reportsTo(Long managerId) {
        return (root, query, builder) -> builder.equal(root.get("manager").get("id"), managerId);
    }

    private static Specification<Employee> hasRole(Role role) {
        return (root, query, builder) -> builder.equal(root.get("role"), role);
    }

    private static Specification<Employee> hasStatus(EmployeeStatus status) {
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    private static Specification<Employee> nameOrEmailContains(String term) {
        String pattern = "%" + term.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("firstName")), pattern),
                builder.like(builder.lower(root.get("lastName")), pattern),
                builder.like(builder.lower(root.get("email")), pattern));
    }
}
