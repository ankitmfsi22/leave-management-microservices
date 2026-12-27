package com.mindfire.leavemanagement.leaveservice.service.impl;

import static com.mindfire.leavemanagement.leaveservice.support.TestDataFactory.LEAVE_END;
import static com.mindfire.leavemanagement.leaveservice.support.TestDataFactory.LEAVE_START;
import static com.mindfire.leavemanagement.leaveservice.support.TestDataFactory.employeeSummary;
import static com.mindfire.leavemanagement.leaveservice.support.TestDataFactory.pendingLeave;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mindfire.leavemanagement.leaveservice.client.EmployeeClient;
import com.mindfire.leavemanagement.leaveservice.dto.request.ApplyLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.request.ReviewLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveRequestResponse;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveBalance;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.enums.Role;
import com.mindfire.leavemanagement.leaveservice.exception.BadRequestException;
import com.mindfire.leavemanagement.leaveservice.exception.ConflictException;
import com.mindfire.leavemanagement.leaveservice.exception.ForbiddenOperationException;
import com.mindfire.leavemanagement.leaveservice.exception.InsufficientLeaveBalanceException;
import com.mindfire.leavemanagement.leaveservice.mapper.LeaveRequestMapper;
import com.mindfire.leavemanagement.leaveservice.notification.LeaveDecisionEvent;
import com.mindfire.leavemanagement.leaveservice.repository.LeaveBalanceRepository;
import com.mindfire.leavemanagement.leaveservice.repository.LeaveRequestRepository;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.leaveservice.security.LeaveAccessPolicy;
import com.mindfire.leavemanagement.leaveservice.service.LeaveBalanceService;
import com.mindfire.leavemanagement.leaveservice.service.WorkingDayCalculator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LeaveRequestServiceImplTest {

    private static final String TENANT = "mindfire";
    private static final int YEAR = 2026;

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;

    @Mock
    private LeaveBalanceService leaveBalanceService;

    @Mock
    private EmployeeClient employeeClient;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private Clock clock;

    @Spy
    private WorkingDayCalculator workingDayCalculator = new WorkingDayCalculatorImpl();

    @Spy
    private LeaveAccessPolicy leaveAccessPolicy = new LeaveAccessPolicy();

    @Spy
    private LeaveRequestMapper leaveRequestMapper = new LeaveRequestMapper();

    @InjectMocks
    private LeaveRequestServiceImpl leaveRequestService;

    private final AuthenticatedUser employee = new AuthenticatedUser(5L, Role.EMPLOYEE, TENANT);
    private final AuthenticatedUser manager = new AuthenticatedUser(2L, Role.MANAGER, TENANT);

    @BeforeEach
    void setUp() {
        lenient().when(clock.instant()).thenReturn(Instant.parse("2026-12-01T10:00:00Z"));
        lenient().when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @Test
    void applyLeaveCountsWorkingDaysAndCopiesEmployeeDetails() {
        when(leaveRequestRepository.existsOverlappingLeave(eq(5L), eq(LEAVE_START), eq(LEAVE_END), any()))
                .thenReturn(false);
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndLeaveYear(5L, LeaveType.CASUAL, YEAR))
                .thenReturn(Optional.of(new LeaveBalance(5L, LeaveType.CASUAL, YEAR, 12)));
        when(leaveRequestRepository.sumDaysByStatusInPeriod(
                        eq(5L), eq(LeaveType.CASUAL), eq(LeaveStatus.PENDING), any(), any()))
                .thenReturn(0L);
        when(employeeClient.getEmployee(5L)).thenReturn(employeeSummary(5L, Role.EMPLOYEE, 2L));
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(invocation -> {
            LeaveRequest saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });

        LeaveRequestResponse response = leaveRequestService.applyLeave(applyRequest(), employee);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.totalDays()).isEqualTo(3);
        assertThat(response.employeeName()).isEqualTo("Name5");
        assertThat(response.status()).isEqualTo(LeaveStatus.PENDING);
        verify(leaveBalanceService).initializeBalances(5L, YEAR);
    }

    @Test
    void applyLeaveRejectsOverlappingLeaveWithoutCallingEmployeeService() {
        when(leaveRequestRepository.existsOverlappingLeave(eq(5L), eq(LEAVE_START), eq(LEAVE_END), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> leaveRequestService.applyLeave(applyRequest(), employee))
                .isInstanceOf(ConflictException.class);
        verify(employeeClient, never()).getEmployee(anyLong());
    }

    @Test
    void applyLeaveRejectsWhenPendingLeavesUseTheBalance() {
        when(leaveRequestRepository.existsOverlappingLeave(eq(5L), eq(LEAVE_START), eq(LEAVE_END), any()))
                .thenReturn(false);
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndLeaveYear(5L, LeaveType.CASUAL, YEAR))
                .thenReturn(Optional.of(new LeaveBalance(5L, LeaveType.CASUAL, YEAR, 4)));
        when(leaveRequestRepository.sumDaysByStatusInPeriod(
                        eq(5L), eq(LeaveType.CASUAL), eq(LeaveStatus.PENDING), any(), any()))
                .thenReturn(2L);

        assertThatThrownBy(() -> leaveRequestService.applyLeave(applyRequest(), employee))
                .isInstanceOf(InsufficientLeaveBalanceException.class);
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void approveLeaveByManagerConsumesBalanceAndPublishesEvent() {
        LeaveRequest leaveRequest = pendingLeave(100L, 5L, 2L);
        LeaveBalance balance = new LeaveBalance(5L, LeaveType.CASUAL, YEAR, 12);
        when(leaveRequestRepository.findById(100L)).thenReturn(Optional.of(leaveRequest));
        when(employeeClient.getEmployee(5L)).thenReturn(employeeSummary(5L, Role.EMPLOYEE, 2L));
        when(employeeClient.getEmployee(2L)).thenReturn(employeeSummary(2L, Role.MANAGER, 1L));
        when(leaveBalanceRepository.findForUpdate(5L, LeaveType.CASUAL, YEAR)).thenReturn(Optional.of(balance));

        LeaveRequestResponse response =
                leaveRequestService.approveLeave(100L, new ReviewLeaveRequest(" Enjoy "), manager);

        assertThat(response.status()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(response.reviewedByName()).isEqualTo("Name2");
        assertThat(response.reviewerComment()).isEqualTo("Enjoy");
        assertThat(balance.getUsedDays()).isEqualTo(3);
        verify(eventPublisher).publishEvent(any(LeaveDecisionEvent.class));
    }

    @Test
    void approveLeaveRejectsReviewingOwnLeave() {
        when(leaveRequestRepository.findById(100L)).thenReturn(Optional.of(pendingLeave(100L, 2L, 1L)));
        when(employeeClient.getEmployee(2L)).thenReturn(employeeSummary(2L, Role.MANAGER, 1L));

        assertThatThrownBy(() -> leaveRequestService.approveLeave(100L, null, manager))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(leaveBalanceRepository, never()).findForUpdate(anyLong(), any(), anyInt());
    }

    @Test
    void rejectLeaveRequiresComment() {
        assertThatThrownBy(() -> leaveRequestService.rejectLeave(100L, new ReviewLeaveRequest("  "), manager))
                .isInstanceOf(BadRequestException.class);
        verify(leaveRequestRepository, never()).findById(anyLong());
    }

    @Test
    void cancelLeaveRejectsOtherEmployeesLeave() {
        when(leaveRequestRepository.findById(100L)).thenReturn(Optional.of(pendingLeave(100L, 7L, 2L)));

        assertThatThrownBy(() -> leaveRequestService.cancelLeave(100L, employee))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void getLeaveUsesCopiedManagerWithoutCallingEmployeeService() {
        when(leaveRequestRepository.findById(100L)).thenReturn(Optional.of(pendingLeave(100L, 7L, 2L)));

        LeaveRequestResponse response = leaveRequestService.getLeave(100L, manager);

        assertThat(response.employeeId()).isEqualTo(7L);
        verify(employeeClient, never()).getEmployee(anyLong());
    }

    @Test
    void getLeaveRejectsUnrelatedEmployee() {
        when(leaveRequestRepository.findById(100L)).thenReturn(Optional.of(pendingLeave(100L, 7L, 2L)));

        assertThatThrownBy(() -> leaveRequestService.getLeave(100L, employee))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    private ApplyLeaveRequest applyRequest() {
        return new ApplyLeaveRequest(LeaveType.CASUAL, LEAVE_START, LEAVE_END, " Family function ");
    }
}
