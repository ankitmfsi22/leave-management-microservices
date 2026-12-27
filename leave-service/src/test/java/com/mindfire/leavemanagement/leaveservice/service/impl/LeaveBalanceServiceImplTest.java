package com.mindfire.leavemanagement.leaveservice.service.impl;

import static com.mindfire.leavemanagement.leaveservice.support.TestDataFactory.employeeSummary;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mindfire.leavemanagement.leaveservice.client.EmployeeClient;
import com.mindfire.leavemanagement.leaveservice.config.LeaveProperties;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveBalanceResponse;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveBalance;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.enums.Role;
import com.mindfire.leavemanagement.leaveservice.exception.ForbiddenOperationException;
import com.mindfire.leavemanagement.leaveservice.mapper.LeaveBalanceMapper;
import com.mindfire.leavemanagement.leaveservice.repository.LeaveBalanceRepository;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.leaveservice.security.LeaveAccessPolicy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaveBalanceServiceImplTest {

    private static final String TENANT = "mindfire";
    private static final int YEAR = 2026;

    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;

    @Mock
    private EmployeeClient employeeClient;

    @Mock
    private LeaveProperties leaveProperties;

    @Mock
    private Clock clock;

    @Spy
    private LeaveBalanceMapper leaveBalanceMapper = new LeaveBalanceMapper();

    @Spy
    private LeaveAccessPolicy leaveAccessPolicy = new LeaveAccessPolicy();

    @InjectMocks
    private LeaveBalanceServiceImpl leaveBalanceService;

    @Captor
    private ArgumentCaptor<List<LeaveBalance>> balancesCaptor;

    @BeforeEach
    void setUp() {
        lenient().when(clock.instant()).thenReturn(Instant.parse("2026-12-01T10:00:00Z"));
        lenient().when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @Test
    void getOwnBalancesDoesNotCallEmployeeService() {
        when(leaveBalanceRepository.existsByEmployeeIdAndLeaveYear(5L, YEAR)).thenReturn(true);
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYearOrderByLeaveType(5L, YEAR))
                .thenReturn(List.of(new LeaveBalance(5L, LeaveType.CASUAL, YEAR, 12)));

        List<LeaveBalanceResponse> balances =
                leaveBalanceService.getBalances(5L, new AuthenticatedUser(5L, Role.EMPLOYEE, TENANT));

        assertThat(balances).hasSize(1);
        assertThat(balances.getFirst().remainingDays()).isEqualTo(12);
        verify(employeeClient, never()).getEmployee(anyLong());
    }

    @Test
    void managerCanSeeTeamMemberBalances() {
        when(employeeClient.getEmployee(5L)).thenReturn(employeeSummary(5L, Role.EMPLOYEE, 2L));
        when(leaveBalanceRepository.existsByEmployeeIdAndLeaveYear(5L, YEAR)).thenReturn(true);
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYearOrderByLeaveType(5L, YEAR))
                .thenReturn(List.of());

        List<LeaveBalanceResponse> balances =
                leaveBalanceService.getBalances(5L, new AuthenticatedUser(2L, Role.MANAGER, TENANT));

        assertThat(balances).isEmpty();
    }

    @Test
    void unrelatedEmployeeCannotSeeBalances() {
        when(employeeClient.getEmployee(5L)).thenReturn(employeeSummary(5L, Role.EMPLOYEE, 2L));

        assertThatThrownBy(() -> leaveBalanceService.getBalances(5L, new AuthenticatedUser(9L, Role.EMPLOYEE, TENANT)))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(leaveBalanceRepository, never()).saveAll(any());
    }

    @Test
    void initializeBalancesCreatesOneRowPerLeaveType() {
        when(leaveBalanceRepository.existsByEmployeeIdAndLeaveYear(5L, YEAR)).thenReturn(false);
        when(leaveProperties.quotaFor(any(LeaveType.class))).thenReturn(10);

        leaveBalanceService.initializeBalances(5L, YEAR);

        verify(leaveBalanceRepository).saveAll(balancesCaptor.capture());
        assertThat(balancesCaptor.getValue())
                .extracting(LeaveBalance::getLeaveType)
                .containsExactly(LeaveType.CASUAL, LeaveType.SICK, LeaveType.EARNED);
    }
}
