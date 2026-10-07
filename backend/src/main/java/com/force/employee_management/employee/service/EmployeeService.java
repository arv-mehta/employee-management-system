package com.force.employee_management.employee.service;

import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.dto.EmployeeRequest;
import com.force.employee_management.employee.dto.EmployeeResponse;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public EmployeeResponse createEmployee(EmployeeRequest request) {

        if (employeeRepository.existsByEmployeeCode(request.getEmployeeCode())) {
            throw new BusinessException("Employee code already exists");
        }

        if (employeeRepository.existsByMobileNumber(request.getMobileNumber())) {
            throw new BusinessException("Mobile number already exists");
        }

        if (userRepository.findByUsername(request.getEmployeeCode()).isPresent()) {
            throw new BusinessException("User account already exists");
        }

        Employee employee = mapToEntity(request);

        Employee savedEmployee = employeeRepository.save(employee);

        createEmployeeUser(savedEmployee);

        return mapToResponse(savedEmployee);
    }

    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public EmployeeResponse getEmployeeById(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        return mapToResponse(employee);
    }

    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        employee.setEmployeeCode(request.getEmployeeCode());
        employee.setFullName(request.getFullName());
        employee.setFatherName(request.getFatherName());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setMobileNumber(request.getMobileNumber());
        employee.setEmail(request.getEmail());
        employee.setCurrentAddress(request.getCurrentAddress());
        employee.setPermanentAddress(request.getPermanentAddress());
        employee.setDesignation(request.getDesignation());
        employee.setDepartment(request.getDepartment());
        employee.setSkillSet(request.getSkillSet());
        employee.setDateOfJoining(request.getDateOfJoining());
        employee.setEmploymentStatus(request.getEmploymentStatus());
        employee.setReportingManager(request.getReportingManager());
        employee.setWorkLocation(request.getWorkLocation());
        employee.setSalary(request.getSalary());
        employee.setSalaryType(request.getSalaryType());

        return mapToResponse(employeeRepository.save(employee));
    }

    public void deactivateEmployee(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        employee.setEmploymentStatus(EmployeeStatus.INACTIVE);

        employeeRepository.save(employee);
    }

    private Employee mapToEntity(EmployeeRequest request) {

        Employee employee = new Employee();

        employee.setEmployeeCode(request.getEmployeeCode());
        employee.setFullName(request.getFullName());
        employee.setFatherName(request.getFatherName());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setMobileNumber(request.getMobileNumber());
        employee.setEmail(request.getEmail());
        employee.setCurrentAddress(request.getCurrentAddress());
        employee.setPermanentAddress(request.getPermanentAddress());
        employee.setDesignation(request.getDesignation());
        employee.setDepartment(request.getDepartment());
        employee.setSkillSet(request.getSkillSet());
        employee.setDateOfJoining(request.getDateOfJoining());
        employee.setEmploymentStatus(request.getEmploymentStatus());
        employee.setReportingManager(request.getReportingManager());
        employee.setWorkLocation(request.getWorkLocation());
        employee.setSalary(request.getSalary());
        employee.setSalaryType(request.getSalaryType());

        return employee;
    }

    private EmployeeResponse mapToResponse(Employee employee) {

        EmployeeResponse response = new EmployeeResponse();

        response.setId(employee.getId());
        response.setEmployeeCode(employee.getEmployeeCode());
        response.setFullName(employee.getFullName());
        response.setFatherName(employee.getFatherName());
        response.setDateOfBirth(employee.getDateOfBirth());
        response.setGender(employee.getGender());
        response.setMobileNumber(employee.getMobileNumber());
        response.setEmail(employee.getEmail());
        response.setCurrentAddress(employee.getCurrentAddress());
        response.setPermanentAddress(employee.getPermanentAddress());
        response.setDesignation(employee.getDesignation());
        response.setDepartment(employee.getDepartment());
        response.setSkillSet(employee.getSkillSet());
        response.setDateOfJoining(employee.getDateOfJoining());
        response.setEmploymentStatus(employee.getEmploymentStatus());
        response.setReportingManager(employee.getReportingManager());
        response.setWorkLocation(employee.getWorkLocation());
        response.setSalary(employee.getSalary());
        response.setSalaryType(employee.getSalaryType());
        response.setCreatedAt(employee.getCreatedAt());
        response.setUpdatedAt(employee.getUpdatedAt());

        return response;
    }

    private void createEmployeeUser(Employee employee) {

        LocalDateTime now = LocalDateTime.now();

        User user = User.builder()
                .username(employee.getEmployeeCode())
                .password(passwordEncoder.encode(
                        employee.getEmployeeCode() + "@123"
                ))
                .role(Role.EMPLOYEE)
                .employee(employee)
                .enabled(true)
                .createdAt(now)
                .updatedAt(now)
                .build();

        userRepository.save(user);
    }

    public EmployeeResponse getEmployeeForUser(
            Long employeeId,
            String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() == Role.EMPLOYEE) {

            if (user.getEmployee() == null ||
                    !user.getEmployee().getId().equals(employeeId)) {

                throw new BusinessException(
                        "You are not authorized to access this employee"
                );
            }
        }

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        return mapToResponse(employee);
    }
}
