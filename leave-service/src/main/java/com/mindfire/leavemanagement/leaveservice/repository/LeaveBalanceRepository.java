package com.mindfire.leavemanagement.leaveservice.repository;

import com.mindfire.leavemanagement.leaveservice.entity.LeaveBalance;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    List<LeaveBalance> findByEmployeeIdAndLeaveYearOrderByLeaveType(Long employeeId, int leaveYear);

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeAndLeaveYear(
            Long employeeId, LeaveType leaveType, int leaveYear);

    boolean existsByEmployeeIdAndLeaveYear(Long employeeId, int leaveYear);

    /**
     * Locks the balance row (SELECT ... FOR UPDATE) so two approvals can't use the same days.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            """
            select b from LeaveBalance b
            where b.employeeId = :employeeId
              and b.leaveType = :leaveType
              and b.leaveYear = :leaveYear
            """)
    Optional<LeaveBalance> findForUpdate(
            @Param("employeeId") Long employeeId,
            @Param("leaveType") LeaveType leaveType,
            @Param("leaveYear") int leaveYear);
}
