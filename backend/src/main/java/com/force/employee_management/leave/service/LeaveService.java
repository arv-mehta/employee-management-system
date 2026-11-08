package com.force.employee_management.leave.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.leave.dto.LeaveRequestDto;
import com.force.employee_management.leave.dto.LeaveResponse;
import com.force.employee_management.leave.entity.LeaveRequest;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;

import java.util.List;
import java.util.Map;

@Service
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public LeaveService(
            LeaveRequestRepository leaveRequestRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            AuditLogService auditLogService
    ) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getAllLeaves() {
        return leaveRequestRepository.findAllByOrderByStartDateDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getEmployeeLeaves(Long employeeId) {

        if (!employeeRepository.existsById(employeeId)) {
            throw new IllegalArgumentException("Employee not found");
        }

        return leaveRequestRepository
                .findByEmployeeIdOrderByStartDateDesc(employeeId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public LeaveResponse applyLeave(LeaveRequestDto request) {

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found")
                );

        List<LeaveStatus> blockingStatuses = List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

        boolean overlapping = leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employee.getId(),
                        blockingStatuses,
                        request.getEndDate(),
                        request.getStartDate()
                );

        if (overlapping) {
            throw new BusinessException(
                    "Employee already has a pending or approved leave for this period"
            );
        }

        LeaveRequest leave = new LeaveRequest();

        leave.setEmployee(employee);
        leave.setLeaveType(request.getLeaveType());
        leave.setStartDate(request.getStartDate());
        leave.setEndDate(request.getEndDate());
        leave.setReason(request.getReason());
        leave.setStatus(LeaveStatus.PENDING);

        LeaveRequest saved = leaveRequestRepository.save(leave);

        return mapToResponse(saved);
    }

    @Transactional
    public LeaveResponse approveLeave(Long leaveId, String actedByUsername) {

        LeaveRequest leave = getLeave(leaveId);

        if (!LeaveStatus.PENDING.equals(leave.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending leave requests can be approved"
            );
        }

        User approver = getUser(actedByUsername);

        leave.setStatus(LeaveStatus.APPROVED);
        leave.setApprovedBy(approver.getEmployee());
        leave.setActionByUsername(approver.getUsername());

        LeaveRequest saved = leaveRequestRepository.save(leave);
        auditLogService.record(
                approver.getUsername(),
                AuditEntityType.LEAVE_REQUEST,
                saved.getId(),
                "LEAVE_APPROVED",
                Map.of(
                        "status",
                        Map.of(
                                "before", LeaveStatus.PENDING.name(),
                                "after", LeaveStatus.APPROVED.name()
                        ),
                        "employeeId", saved.getEmployee().getId(),
                        "leaveType", saved.getLeaveType()
                )
        );
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getLeavesForUser(String username) {

        Employee employee = getEmployeeForUser(username);

        return leaveRequestRepository
                .findByEmployeeIdOrderByStartDateDesc(employee.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public LeaveResponse applyLeaveForUser(
            LeaveRequestDto request,
            String username
    ) {

        Employee employee = getEmployeeForUser(username);

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        List<LeaveStatus> blockingStatuses =
                List.of(
                        LeaveStatus.PENDING,
                        LeaveStatus.APPROVED
                );

        boolean overlapping =
                leaveRequestRepository
                        .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                                employee.getId(),
                                blockingStatuses,
                                request.getEndDate(),
                                request.getStartDate()
                        );

        if (overlapping) {
            throw new BusinessException(
                    "You already have a pending or approved leave for this period"
            );
        }

        LeaveRequest leave = new LeaveRequest();

        // IMPORTANT:
        // employee comes from authenticated user,
        // NOT from request.getEmployeeId()
        leave.setEmployee(employee);

        leave.setLeaveType(request.getLeaveType());
        leave.setStartDate(request.getStartDate());
        leave.setEndDate(request.getEndDate());
        leave.setReason(request.getReason());
        leave.setStatus(LeaveStatus.PENDING);

        LeaveRequest saved =
                leaveRequestRepository.save(leave);

        return mapToResponse(saved);
    }

    @Transactional
    public LeaveResponse rejectLeave(Long leaveId, String actedByUsername) {

        LeaveRequest leave = getLeave(leaveId);

        if (!LeaveStatus.PENDING.equals(leave.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending leave requests can be rejected"
            );
        }

        User approver = getUser(actedByUsername);

        leave.setStatus(LeaveStatus.REJECTED);
        leave.setApprovedBy(approver.getEmployee());
        leave.setActionByUsername(approver.getUsername());

        LeaveRequest saved = leaveRequestRepository.save(leave);
        auditLogService.record(
                approver.getUsername(),
                AuditEntityType.LEAVE_REQUEST,
                saved.getId(),
                "LEAVE_REJECTED",
                Map.of(
                        "status",
                        Map.of(
                                "before", LeaveStatus.PENDING.name(),
                                "after", LeaveStatus.REJECTED.name()
                        ),
                        "employeeId", saved.getEmployee().getId(),
                        "leaveType", saved.getLeaveType()
                )
        );
        return mapToResponse(saved);
    }

    private LeaveRequest getLeave(Long leaveId) {
        return leaveRequestRepository.findById(leaveId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Leave request not found")
                );
    }

    private LeaveResponse mapToResponse(LeaveRequest leave) {

        LeaveResponse response = new LeaveResponse();

        response.setId(leave.getId());

        response.setEmployeeId(leave.getEmployee().getId());
        response.setEmployeeCode(leave.getEmployee().getEmployeeCode());
        response.setEmployeeName(leave.getEmployee().getFullName());

        response.setLeaveType(leave.getLeaveType());
        response.setStartDate(leave.getStartDate());
        response.setEndDate(leave.getEndDate());
        response.setReason(leave.getReason());
        response.setStatus(leave.getStatus());

        if (leave.getApprovedBy() != null) {
            response.setApprovedBy(leave.getApprovedBy().getId());
        }

        if (leave.getActionByUsername() != null) {
            response.setApprovedByName(leave.getActionByUsername());
        } else if (leave.getApprovedBy() != null) {
            response.setApprovedByName(leave.getApprovedBy().getFullName());
        }

        response.setCreatedAt(leave.getCreatedAt());
        response.setUpdatedAt(leave.getUpdatedAt());

        return response;
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException("Acting user not found")
                );
    }

    private Employee getEmployeeForUser(String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"
                        )
                );

        if (user.getEmployee() == null) {
            throw new IllegalArgumentException(
                    "Employee profile not linked to user"
            );
        }

        return user.getEmployee();
    }
}
