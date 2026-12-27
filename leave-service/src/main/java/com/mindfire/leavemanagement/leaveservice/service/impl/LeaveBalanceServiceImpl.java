package com.mindfire.leavemanagement.leaveservice.service.impl;

import com.mindfire.leavemanagement.leaveservice.client.EmployeeClient;
import com.mindfire.leavemanagement.leaveservice.config.LeaveProperties;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveBalanceResponse;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveBalance;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveType;
import com.mindfire.leavemanagement.leaveservice.mapper.LeaveBalanceMapper;
import com.mindfire.leavemanagement.leaveservice.repository.LeaveBalanceRepository;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.leaveservice.security.LeaveAccessPolicy;
import com.mindfire.leavemanagement.leaveservice.service.LeaveBalanceService;
import java.time.Clock;
import java.time.Year;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaveBalanceServiceImpl implements LeaveBalanceService {

    private static final Logger log = LoggerFactory.getLogger(LeaveBalanceServiceImpl.class);

    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveBalanceMapper leaveBalanceMapper;
    private final EmployeeClient employeeClient;
    private final LeaveAccessPolicy leaveAccessPolicy;
    private final LeaveProperties leaveProperties;
    private final Clock clock;

    public LeaveBalanceServiceImpl(
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveBalanceMapper leaveBalanceMapper,
            EmployeeClient employeeClient,
            LeaveAccessPolicy leaveAccessPolicy,
            LeaveProperties leaveProperties,
            Clock clock) {
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveBalanceMapper = leaveBalanceMapper;
        this.employeeClient = employeeClient;
        this.leaveAccessPolicy = leaveAccessPolicy;
        this.leaveProperties = leaveProperties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void initializeBalances(Long employeeId, int year) {
        if (leaveBalanceRepository.existsByEmployeeIdAndLeaveYear(employeeId, year)) {
            return;
        }
        List<LeaveBalance> balances = Arrays.stream(LeaveType.values())
                .map(leaveType -> new LeaveBalance(employeeId, leaveType, year, leaveProperties.quotaFor(leaveType)))
                .toList();
        leaveBalanceRepository.saveAll(balances);
        log.info("Initialized {} leave balances for employee id={} year={}", balances.size(), employeeId, year);
    }

    @Override
    @Transactional
    public List<LeaveBalanceResponse> getBalances(Long employeeId, AuthenticatedUser currentUser) {
        if (!currentUser.isSelf(employeeId)) {
            leaveAccessPolicy.checkCanViewEmployee(currentUser, employeeClient.getEmployee(employeeId));
        }
        int currentYear = Year.now(clock).getValue();
        initializeBalances(employeeId, currentYear);
        return leaveBalanceRepository.findByEmployeeIdAndLeaveYearOrderByLeaveType(employeeId, currentYear).stream()
                .map(leaveBalanceMapper::toResponse)
                .toList();
    }
}
