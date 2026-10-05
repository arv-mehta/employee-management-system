package com.force.employee_management.leave.service;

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

import java.time.LocalDate;
import java.util.List;

@Service
public class LeaveService {

    private static final String PENDING = "PENDING";
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveService(
            LeaveRequestRepository leaveRequestRepository,
            EmployeeRepository employeeRepository
    ) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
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

        List<String> blockingStatuses = List.of(PENDING, APPROVED);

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
    public LeaveResponse approveLeave(Long leaveId, Long approvedById) {

        LeaveRequest leave = getLeave(leaveId);

        if (!PENDING.equals(leave.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending leave requests can be approved"
            );
        }

        Employee approver = employeeRepository.findById(approvedById)
                .orElseThrow(() ->
                        new IllegalArgumentException("Approving employee not found")
                );

        leave.setStatus(LeaveStatus.APPROVED);
        leave.setApprovedBy(approver);

        return mapToResponse(leaveRequestRepository.save(leave));
    }

    @Transactional
    public LeaveResponse rejectLeave(Long leaveId, Long rejectedById) {

        LeaveRequest leave = getLeave(leaveId);

        if (!PENDING.equals(leave.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending leave requests can be rejected"
            );
        }

        Employee approver = employeeRepository.findById(rejectedById)
                .orElseThrow(() ->
                        new IllegalArgumentException("Rejecting employee not found")
                );

        leave.setStatus(LeaveStatus.REJECTED);
        leave.setApprovedBy(approver);

        return mapToResponse(leaveRequestRepository.save(leave));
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
            response.setApprovedByName(leave.getApprovedBy().getFullName());
        }

        response.setCreatedAt(leave.getCreatedAt());
        response.setUpdatedAt(leave.getUpdatedAt());

        return response;
    }
}
