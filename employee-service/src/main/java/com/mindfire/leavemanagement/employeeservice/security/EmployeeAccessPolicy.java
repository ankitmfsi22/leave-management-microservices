package com.mindfire.leavemanagement.employeeservice.security;

import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import com.mindfire.leavemanagement.employeeservice.exception.ForbiddenOperationException;
import org.springframework.stereotype.Component;

@Component
public class EmployeeAccessPolicy {

    public void checkCanView(AuthenticatedUser user, Employee employee) {
        boolean allowed = user.isAdmin() || user.isSelf(employee.getId()) || employee.isManagedBy(user.id());
        if (!allowed) {
            throw new ForbiddenOperationException("You are not allowed to access this employee's data");
        }
    }
}
