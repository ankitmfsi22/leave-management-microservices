package com.mindfire.leavemanagement.leaveservice.service.impl;

import com.mindfire.leavemanagement.leaveservice.aspect.Auditable;
import com.mindfire.leavemanagement.leaveservice.client.EmployeeClient;
import com.mindfire.leavemanagement.leaveservice.client.EmployeeSummary;
import com.mindfire.leavemanagement.leaveservice.dto.request.ApplyLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.request.LeaveSearchCriteria;
import com.mindfire.leavemanagement.leaveservice.dto.request.ReviewLeaveRequest;
import com.mindfire.leavemanagement.leaveservice.dto.response.LeaveRequestResponse;
import com.mindfire.leavemanagement.leaveservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveBalance;
import com.mindfire.leavemanagement.leaveservice.entity.LeaveRequest;
import com.mindfire.leavemanagement.leaveservice.enums.LeaveStatus;
import com.mindfire.leavemanagement.leaveservice.exception.BadRequestException;
import com.mindfire.leavemanagement.leaveservice.exception.ConflictException;
import com.mindfire.leavemanagement.leaveservice.exception.ForbiddenOperationException;
import com.mindfire.leavemanagement.leaveservice.exception.InsufficientLeaveBalanceException;
import com.mindfire.leavemanagement.leaveservice.exception.ResourceNotFoundException;
import com.mindfire.leavemanagement.leaveservice.mapper.LeaveRequestMapper;
import com.mindfire.leavemanagement.leaveservice.notification.LeaveDecisionEvent;
import com.mindfire.leavemanagement.leaveservice.repository.LeaveBalanceRepository;
import com.mindfire.leavemanagement.leaveservice.repository.LeaveRequestRepository;
import com.mindfire.leavemanagement.leaveservice.security.AuthenticatedUser;
import com.mindfire.leavemanagement.leaveservice.security.LeaveAccessPolicy;
import com.mindfire.leavemanagement.leaveservice.service.LeaveBalanceService;
import com.mindfire.leavemanagement.leaveservice.service.LeaveRequestService;
import com.mindfire.leavemanagement.leaveservice.service.WorkingDayCalculator;
import com.mindfire.leavemanagement.leaveservice.service.specification.LeaveRequestSpecifications;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private static final Logger log = LoggerFactory.getLogger(LeaveRequestServiceImpl.class);
    private static final String RESOURCE = "Leave request";
    private static final Set<LeaveStatus> ACTIVE_STATUSES = EnumSet.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final EmployeeClient employeeClient;
    private final WorkingDayCalculator workingDayCalculator;
    private final LeaveAccessPolicy leaveAccessPolicy;
    private final LeaveRequestMapper leaveRequestMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public LeaveRequestServiceImpl(
            LeaveRequestRepository leaveRequestRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveBalanceService leaveBalanceService,
            EmployeeClient employeeClient,
            WorkingDayCalculator workingDayCalculator,
            LeaveAccessPolicy leaveAccessPolicy,
            LeaveRequestMapper leaveRequestMapper,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.employeeClient = employeeClient;
        this.workingDayCalculator = workingDayCalculator;
        this.leaveAccessPolicy = leaveAccessPolicy;
        this.leaveRequestMapper = leaveRequestMapper;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    @Transactional
    @Auditable(action = "LEAVE_APPLIED")
    public LeaveRequestResponse applyLeave(ApplyLeaveRequest request, AuthenticatedUser currentUser) {
        validateDates(request.startDate(), request.endDate());
        int totalDays = workingDayCalculator.countWorkingDays(request.startDate(), request.endDate());
        if (totalDays == 0) {
            throw new BadRequestException("The selected dates contain no working days");
        }
        if (leaveRequestRepository.existsOverlappingLeave(
                currentUser.id(), request.startDate(), request.endDate(), ACTIVE_STATUSES)) {
            throw new ConflictException("You already have a leave request that overlaps these dates");
        }
        ensureSufficientBalance(currentUser.id(), request, totalDays);
        EmployeeSummary employee = activeEmployee(currentUser.id());

        LeaveRequest saved = leaveRequestRepository.save(leaveRequestMapper.toEntity(request, employee, totalDays));
        log.info("Leave id={} applied by employee id={} for {} day(s)", saved.getId(), employee.id(), totalDays);
        return leaveRequestMapper.toResponse(saved);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @Auditable(action = "LEAVE_APPROVED")
    public LeaveRequestResponse approveLeave(Long leaveId, ReviewLeaveRequest request, AuthenticatedUser reviewer) {
        LeaveRequest leaveRequest = findLeave(leaveId);
        EmployeeSummary applicant = employeeClient.getEmployee(leaveRequest.getEmployeeId());
        leaveAccessPolicy.checkCanReview(reviewer, applicant);
        EmployeeSummary reviewerEmployee = activeEmployee(reviewer.id());

        LeaveBalance balance = leaveBalanceRepository
                .findForUpdate(
                        applicant.id(),
                        leaveRequest.getLeaveType(),
                        leaveRequest.getStartDate().getYear())
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance", applicant.id()));
        leaveRequest.approve(reviewer.id(), reviewerEmployee.fullName(), commentOf(request), clock.instant());
        balance.consume(leaveRequest.getTotalDays());

        eventPublisher.publishEvent(LeaveDecisionEvent.from(leaveRequest, applicant.email()));
        log.info("Leave id={} approved by employee id={}", leaveId, reviewer.id());
        return leaveRequestMapper.toResponse(leaveRequest);
    }

    @Override
    @Transactional
    @Auditable(action = "LEAVE_REJECTED")
    public LeaveRequestResponse rejectLeave(Long leaveId, ReviewLeaveRequest request, AuthenticatedUser reviewer) {
        String comment = commentOf(request);
        if (comment == null) {
            throw new BadRequestException("A comment is required when rejecting a leave request");
        }
        LeaveRequest leaveRequest = findLeave(leaveId);
        EmployeeSummary applicant = employeeClient.getEmployee(leaveRequest.getEmployeeId());
        leaveAccessPolicy.checkCanReview(reviewer, applicant);
        EmployeeSummary reviewerEmployee = activeEmployee(reviewer.id());

        leaveRequest.reject(reviewer.id(), reviewerEmployee.fullName(), comment, clock.instant());

        eventPublisher.publishEvent(LeaveDecisionEvent.from(leaveRequest, applicant.email()));
        log.info("Leave id={} rejected by employee id={}", leaveId, reviewer.id());
        return leaveRequestMapper.toResponse(leaveRequest);
    }

    @Override
    @Transactional
    @Auditable(action = "LEAVE_CANCELLED")
    public LeaveRequestResponse cancelLeave(Long leaveId, AuthenticatedUser currentUser) {
        LeaveRequest leaveRequest = findLeave(leaveId);
        if (!leaveRequest.belongsTo(currentUser.id())) {
            throw new ForbiddenOperationException("You can cancel only your own leave requests");
        }
        leaveRequest.cancel();
        log.info("Leave id={} cancelled by employee id={}", leaveId, currentUser.id());
        return leaveRequestMapper.toResponse(leaveRequest);
    }

    @Override
    public LeaveRequestResponse getLeave(Long leaveId, AuthenticatedUser currentUser) {
        LeaveRequest leaveRequest = findLeave(leaveId);
        leaveAccessPolicy.checkCanView(currentUser, leaveRequest);
        return leaveRequestMapper.toResponse(leaveRequest);
    }

    @Override
    public PageResponse<LeaveRequestResponse> getMyLeaves(
            LeaveSearchCriteria criteria, AuthenticatedUser currentUser, Pageable pageable) {
        return search(LeaveRequestSpecifications.matching(criteria.forEmployee(currentUser.id())), pageable);
    }

    @Override
    public PageResponse<LeaveRequestResponse> getTeamLeaves(
            LeaveSearchCriteria criteria, AuthenticatedUser manager, Pageable pageable) {
        return search(
                LeaveRequestSpecifications.ofTeam(manager.id()).and(LeaveRequestSpecifications.matching(criteria)),
                pageable);
    }

    @Override
    public PageResponse<LeaveRequestResponse> getAllLeaves(LeaveSearchCriteria criteria, Pageable pageable) {
        return search(LeaveRequestSpecifications.matching(criteria), pageable);
    }

    private PageResponse<LeaveRequestResponse> search(Specification<LeaveRequest> specification, Pageable pageable) {
        return PageResponse.from(
                leaveRequestRepository.findAll(specification, pageable).map(leaveRequestMapper::toResponse));
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("End date must be on or after start date");
        }
        if (startDate.isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Leave cannot be applied for past dates");
        }
        if (startDate.getYear() != endDate.getYear()) {
            throw new BadRequestException("A leave request cannot span two calendar years, please split it");
        }
    }

    private void ensureSufficientBalance(Long employeeId, ApplyLeaveRequest request, int requestedDays) {
        int year = request.startDate().getYear();
        leaveBalanceService.initializeBalances(employeeId, year);
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeAndLeaveYear(employeeId, request.leaveType(), year)
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance", employeeId));

        long pendingDays = leaveRequestRepository.sumDaysByStatusInPeriod(
                employeeId,
                request.leaveType(),
                LeaveStatus.PENDING,
                LocalDate.of(year, 1, 1),
                LocalDate.of(year, 12, 31));
        int availableDays = (int) (balance.getRemainingDays() - pendingDays);
        if (availableDays < requestedDays) {
            throw new InsufficientLeaveBalanceException(request.leaveType(), Math.max(availableDays, 0), requestedDays);
        }
    }

    private LeaveRequest findLeave(Long leaveId) {
        return leaveRequestRepository
                .findById(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, leaveId));
    }

    private EmployeeSummary activeEmployee(Long employeeId) {
        EmployeeSummary employee = employeeClient.getEmployee(employeeId);
        if (!employee.active()) {
            throw new ForbiddenOperationException("Inactive employees cannot perform this action");
        }
        return employee;
    }

    private static String commentOf(ReviewLeaveRequest request) {
        return request == null ? null : request.trimmedComment();
    }
}
