package com.mindfire.leavemanagement.leaveservice.repository;

import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import java.time.LocalDate;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeaveRequestRepository
        extends JpaRepository<LeaveRequest, Long>, JpaSpecificationExecutor<LeaveRequest> {

    @Query(
            """
            select count(l) > 0 from LeaveRequest l
            where l.employeeId = :employeeId
              and l.status in :statuses
              and l.startDate <= :endDate
              and l.endDate >= :startDate
            """)
    boolean existsOverlappingLeave(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("statuses") Collection<LeaveStatus> statuses);

    /**
     * Days already pending in the year, kept aside from the balance so an employee cannot over-apply.
     */
    @Query(
            """
            select coalesce(sum(l.totalDays), 0) from LeaveRequest l
            where l.employeeId = :employeeId
              and l.leaveType = :leaveType
              and l.status = :status
              and l.startDate between :periodStart and :periodEnd
            """)
    long sumDaysByStatusInPeriod(
            @Param("employeeId") Long employeeId,
            @Param("leaveType") LeaveType leaveType,
            @Param("status") LeaveStatus status,
            @Param("periodStart") LocalDate periodStart,
            @Param("periodEnd") LocalDate periodEnd);
}
