package com.mindfire.leavemanagement.leaveservice.entity;

import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.exception.InvalidLeaveStateException;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Employee name, email and manager are copied from the employee service when the leave is applied,
 * so list and detail APIs do not need a remote call.
 */
@Entity
@Table(
        name = "leave_requests",
        indexes = {
            @Index(name = "idx_leave_requests_tenant_employee_status", columnList = "tenant_id, employee_id, status"),
            @Index(name = "idx_leave_requests_tenant_manager_status", columnList = "tenant_id, manager_id, status"),
            @Index(name = "idx_leave_requests_tenant_dates", columnList = "tenant_id, start_date, end_date")
        },
        check = {
            @CheckConstraint(name = "ck_leave_requests_dates", constraint = "end_date >= start_date"),
            @CheckConstraint(name = "ck_leave_requests_total_days", constraint = "total_days > 0")
        })
public class LeaveRequest extends BaseEntity {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "employee_code", nullable = false, length = 20)
    private String employeeCode;

    @Column(name = "employee_name", nullable = false, length = 101)
    private String employeeName;

    @Column(name = "employee_email", nullable = false, length = 150)
    private String employeeEmail;

    @Column(name = "manager_id")
    private Long managerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 20)
    private LeaveType leaveType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "total_days", nullable = false)
    private int totalDays;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveStatus status = LeaveStatus.PENDING;

    @Column(name = "reviewed_by_id")
    private Long reviewedById;

    @Column(name = "reviewed_by_name", length = 101)
    private String reviewedByName;

    @Column(name = "reviewer_comment", length = 500)
    private String reviewerComment;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected LeaveRequest() {}

    public LeaveRequest(
            Long employeeId,
            String employeeCode,
            String employeeName,
            String employeeEmail,
            Long managerId,
            LeaveType leaveType,
            LocalDate startDate,
            LocalDate endDate,
            int totalDays,
            String reason) {
        this.employeeId = employeeId;
        this.employeeCode = employeeCode;
        this.employeeName = employeeName;
        this.employeeEmail = employeeEmail;
        this.managerId = managerId;
        this.leaveType = leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalDays = totalDays;
        this.reason = reason;
    }

    public void approve(Long reviewerId, String reviewerName, String comment, Instant reviewedAt) {
        ensurePending("approved");
        this.status = LeaveStatus.APPROVED;
        markReviewed(reviewerId, reviewerName, comment, reviewedAt);
    }

    public void reject(Long reviewerId, String reviewerName, String comment, Instant reviewedAt) {
        ensurePending("rejected");
        this.status = LeaveStatus.REJECTED;
        markReviewed(reviewerId, reviewerName, comment, reviewedAt);
    }

    public void cancel() {
        ensurePending("cancelled");
        this.status = LeaveStatus.CANCELLED;
    }

    public boolean isPending() {
        return status == LeaveStatus.PENDING;
    }

    public boolean belongsTo(Long userId) {
        return Objects.equals(employeeId, userId);
    }

    public boolean isManagedBy(Long userId) {
        return managerId != null && Objects.equals(managerId, userId);
    }

    private void ensurePending(String action) {
        if (!isPending()) {
            throw new InvalidLeaveStateException(getId(), status, action);
        }
    }

    private void markReviewed(Long reviewerId, String reviewerName, String comment, Instant reviewedAt) {
        this.reviewedById = reviewerId;
        this.reviewedByName = reviewerName;
        this.reviewerComment = comment;
        this.reviewedAt = reviewedAt;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getEmployeeEmail() {
        return employeeEmail;
    }

    public Long getManagerId() {
        return managerId;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public int getTotalDays() {
        return totalDays;
    }

    public String getReason() {
        return reason;
    }

    public LeaveStatus getStatus() {
        return status;
    }

    public Long getReviewedById() {
        return reviewedById;
    }

    public String getReviewedByName() {
        return reviewedByName;
    }

    public String getReviewerComment() {
        return reviewerComment;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
