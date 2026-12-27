package com.mindfire.leavemanagement.leaveservice.entity;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.exception.InsufficientLeaveBalanceException;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "leave_balances",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_leave_balances_tenant_employee_type_year",
                        columnNames = {"tenant_id", "employee_id", "leave_type", "leave_year"}),
        check =
                @CheckConstraint(
                        name = "ck_leave_balances_used_days",
                        constraint = "used_days >= 0 AND used_days <= allocated_days"))
public class LeaveBalance extends BaseEntity {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 20)
    private LeaveType leaveType;

    @Column(name = "leave_year", nullable = false)
    private int leaveYear;

    @Column(name = "allocated_days", nullable = false)
    private int allocatedDays;

    @Column(name = "used_days", nullable = false)
    private int usedDays;

    protected LeaveBalance() {}

    public LeaveBalance(Long employeeId, LeaveType leaveType, int leaveYear, int allocatedDays) {
        this.employeeId = employeeId;
        this.leaveType = leaveType;
        this.leaveYear = leaveYear;
        this.allocatedDays = allocatedDays;
        this.usedDays = 0;
    }

    public int getRemainingDays() {
        return allocatedDays - usedDays;
    }

    public boolean hasSufficientBalance(int days) {
        return getRemainingDays() >= days;
    }

    public void consume(int days) {
        if (!hasSufficientBalance(days)) {
            throw new InsufficientLeaveBalanceException(leaveType, getRemainingDays(), days);
        }
        this.usedDays += days;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public int getLeaveYear() {
        return leaveYear;
    }

    public int getAllocatedDays() {
        return allocatedDays;
    }

    public int getUsedDays() {
        return usedDays;
    }
}
