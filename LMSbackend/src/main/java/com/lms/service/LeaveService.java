package com.lms.service;

import com.lms.dto.*;
import com.lms.entity.Employee;
import com.lms.entity.LeaveBalance;
import com.lms.entity.LeaveRequest;
import com.lms.entity.LeaveRequestStatus;
import com.lms.entity.LeaveType;
import com.lms.exception.BadRequestException;
import com.lms.exception.DuplicateResourceException;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.LeaveBalanceRepository;
import com.lms.repository.LeaveRequestRepository;
import com.lms.repository.LeaveTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class LeaveService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final EmployeeService employeeService;

    public LeaveService(LeaveTypeRepository leaveTypeRepository,
                        LeaveRequestRepository leaveRequestRepository,
                        LeaveBalanceRepository leaveBalanceRepository,
                        EmployeeService employeeService) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.employeeService = employeeService;
    }

    public LeaveTypeResponse createLeaveType(CreateLeaveTypeRequest request) {
        if (leaveTypeRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Leave type with name '" + request.getName() + "' already exists");
        }

        LeaveType leaveType = new LeaveType();
        leaveType.setName(request.getName().trim().toUpperCase());
        leaveType.setDescription(request.getDescription());
        leaveType.setIsPaid(request.getIsPaid());
        leaveType.setMaxDaysPerYear(request.getMaxDaysPerYear());

        LeaveType saved = leaveTypeRepository.save(leaveType);
        return mapToTypeResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeResponse> getAllLeaveTypes() {
        List<LeaveType> types = leaveTypeRepository.findAll();
        List<LeaveTypeResponse> responses = new ArrayList<>();
        for (LeaveType lt : types) {
            responses.add(mapToTypeResponse(lt));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public LeaveType getLeaveTypeEntityById(Long id) {
        Optional<LeaveType> optionalType = leaveTypeRepository.findById(id);
        if (optionalType.isEmpty()) {
            throw new ResourceNotFoundException("Leave type not found with id: " + id);
        }
        return optionalType.get();
    }

    public LeaveRequestResponse applyLeave(ApplyLeaveRequest request) {
        Employee employee = employeeService.getEmployeeEntityById(request.getEmployeeId());
        LeaveType leaveType = getLeaveTypeEntityById(request.getLeaveTypeId());

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BadRequestException("Leave start date cannot be after end date");
        }

        // +1 because both start date and end date are inclusive
        int totalDays = (int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1;
        int requestYear = request.getStartDate().getYear();

        if (Boolean.TRUE.equals(leaveType.getIsPaid())) {
            LeaveBalance balance = getOrCreateLeaveBalance(employee, leaveType, requestYear);
            if (balance.getBalanceDays() < totalDays) {
                throw new BadRequestException("Insufficient leave balance for " + leaveType.getName() +
                        ". Available: " + balance.getBalanceDays() + " days, requested: " + totalDays + " days.");
            }
        }

        LeaveRequest leaveRequest = new LeaveRequest();
        leaveRequest.setEmployee(employee);
        leaveRequest.setLeaveType(leaveType);
        leaveRequest.setStartDate(request.getStartDate());
        leaveRequest.setEndDate(request.getEndDate());
        leaveRequest.setTotalDays(totalDays);
        leaveRequest.setReason(request.getReason());
        leaveRequest.setStatus(LeaveRequestStatus.PENDING);

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        return mapToRequestResponse(saved);
    }

    public LeaveRequestResponse updateLeave(Long id, ApplyLeaveRequest request) {
        Optional<LeaveRequest> optionalLeave = leaveRequestRepository.findById(id);
        if (optionalLeave.isEmpty()) {
            throw new ResourceNotFoundException("Leave request not found with id: " + id);
        }
        LeaveRequest leave = optionalLeave.get();

        if (leave.getStatus() != LeaveRequestStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be updated");
        }
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BadRequestException("Leave start date cannot be after end date");
        }

        LeaveType leaveType = getLeaveTypeEntityById(request.getLeaveTypeId());
        int totalDays = (int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1;
        int requestYear = request.getStartDate().getYear();

        if (Boolean.TRUE.equals(leaveType.getIsPaid())) {
            LeaveBalance balance = getOrCreateLeaveBalance(leave.getEmployee(), leaveType, requestYear);
            if (balance.getBalanceDays() < totalDays) {
                throw new BadRequestException("Insufficient leave balance for " + leaveType.getName() +
                        ". Available: " + balance.getBalanceDays() + " days, requested: " + totalDays + " days.");
            }
        }

        leave.setLeaveType(leaveType);
        leave.setStartDate(request.getStartDate());
        leave.setEndDate(request.getEndDate());
        leave.setTotalDays(totalDays);
        leave.setReason(request.getReason());

        LeaveRequest updated = leaveRequestRepository.save(leave);
        return mapToRequestResponse(updated);
    }

    public void deleteLeave(Long id) {
        Optional<LeaveRequest> optionalLeave = leaveRequestRepository.findById(id);
        if (optionalLeave.isEmpty()) {
            throw new ResourceNotFoundException("Leave request not found with id: " + id);
        }
        LeaveRequest leave = optionalLeave.get();
        if (leave.getStatus() != LeaveRequestStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be cancelled/deleted");
        }
        leaveRequestRepository.delete(leave);
    }

    public LeaveRequestResponse approveLeave(Long id) {
        Optional<LeaveRequest> optionalLeave = leaveRequestRepository.findById(id);
        if (optionalLeave.isEmpty()) {
            throw new ResourceNotFoundException("Leave request not found with id: " + id);
        }
        LeaveRequest leave = optionalLeave.get();

        if (leave.getStatus() != LeaveRequestStatus.PENDING) {
            throw new BadRequestException("Cannot approve leave request that is already " + leave.getStatus());
        }

        if (Boolean.TRUE.equals(leave.getLeaveType().getIsPaid())) {
            int requestYear = leave.getStartDate().getYear();
            LeaveBalance balance = getOrCreateLeaveBalance(leave.getEmployee(), leave.getLeaveType(), requestYear);
            if (balance.getBalanceDays() < leave.getTotalDays()) {
                throw new BadRequestException("Cannot approve: insufficient balance. Available: " +
                        balance.getBalanceDays() + ", required: " + leave.getTotalDays());
            }
            balance.setUsedDays(balance.getUsedDays() + leave.getTotalDays());
            balance.setBalanceDays(balance.getBalanceDays() - leave.getTotalDays());
            leaveBalanceRepository.save(balance);
        }

        leave.setStatus(LeaveRequestStatus.APPROVED);
        LeaveRequest updated = leaveRequestRepository.save(leave);
        return mapToRequestResponse(updated);
    }

    public LeaveRequestResponse rejectLeave(Long id, RejectLeaveRequest request) {
        Optional<LeaveRequest> optionalLeave = leaveRequestRepository.findById(id);
        if (optionalLeave.isEmpty()) {
            throw new ResourceNotFoundException("Leave request not found with id: " + id);
        }
        LeaveRequest leave = optionalLeave.get();

        if (leave.getStatus() != LeaveRequestStatus.PENDING) {
            throw new BadRequestException("Cannot reject leave request that is already " + leave.getStatus());
        }

        leave.setStatus(LeaveRequestStatus.REJECTED);
        leave.setRejectionReason(request.getRejectionReason());
        LeaveRequest updated = leaveRequestRepository.save(leave);
        return mapToRequestResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> getAllLeaveRequests(LeaveRequestStatus status) {
        List<LeaveRequest> requests;
        if (status != null) {
            requests = leaveRequestRepository.findByStatus(status);
        } else {
            requests = leaveRequestRepository.findAll();
        }

        List<LeaveRequestResponse> responses = new ArrayList<>();
        for (LeaveRequest req : requests) {
            responses.add(mapToRequestResponse(req));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> getEmployeeLeaveRequests(Long employeeId) {
        employeeService.getEmployeeEntityById(employeeId);
        List<LeaveRequest> requests = leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId);
        List<LeaveRequestResponse> responses = new ArrayList<>();
        for (LeaveRequest req : requests) {
            responses.add(mapToRequestResponse(req));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getEmployeeLeaveBalances(Long employeeId, Integer year) {
        employeeService.getEmployeeEntityById(employeeId);

        int targetYear;
        if (year != null) {
            targetYear = year;
        } else {
            targetYear = LocalDate.now().getYear();
        }

        List<LeaveBalance> balances = leaveBalanceRepository.findByEmployeeIdAndYear(employeeId, targetYear);
        List<LeaveBalanceResponse> responses = new ArrayList<>();
        for (LeaveBalance bal : balances) {
            responses.add(mapToBalanceResponse(bal));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public int calculateUnpaidLeaveDaysInMonth(Long employeeId, int year, int month) {
        LocalDate monthStart = LocalDate.of(year, month, 1);
        LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findApprovedLeavesInPeriod(
                employeeId, LeaveRequestStatus.APPROVED, monthStart, monthEnd);

        int totalUnpaidDays = 0;
        for (LeaveRequest req : approvedLeaves) {
            if (Boolean.FALSE.equals(req.getLeaveType().getIsPaid())) {
                // Only count the days that fall inside the target month
                LocalDate overlapStart = req.getStartDate();
                if (overlapStart.isBefore(monthStart)) {
                    overlapStart = monthStart;
                }

                LocalDate overlapEnd = req.getEndDate();
                if (overlapEnd.isAfter(monthEnd)) {
                    overlapEnd = monthEnd;
                }

                if (!overlapStart.isAfter(overlapEnd)) {
                    int days = (int) ChronoUnit.DAYS.between(overlapStart, overlapEnd) + 1;
                    totalUnpaidDays += days;
                }
            }
        }
        return totalUnpaidDays;
    }

    public LeaveBalance getOrCreateLeaveBalance(Employee employee, LeaveType leaveType, int year) {
        Optional<LeaveBalance> existingOpt = leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndYear(
                employee.getId(), leaveType.getId(), year);

        if (existingOpt.isPresent()) {
            return existingOpt.get();
        }

        int maxDays = 0;
        if (leaveType.getMaxDaysPerYear() != null) {
            maxDays = leaveType.getMaxDaysPerYear();
        }

        LeaveBalance newBalance = new LeaveBalance();
        newBalance.setEmployee(employee);
        newBalance.setLeaveType(leaveType);
        newBalance.setYear(year);
        newBalance.setTotalDays(maxDays);
        newBalance.setUsedDays(0);
        newBalance.setBalanceDays(maxDays);
        return leaveBalanceRepository.save(newBalance);
    }

    private LeaveTypeResponse mapToTypeResponse(LeaveType lt) {
        LeaveTypeResponse response = new LeaveTypeResponse();
        response.setId(lt.getId());
        response.setName(lt.getName());
        response.setDescription(lt.getDescription());
        response.setIsPaid(lt.getIsPaid());
        response.setMaxDaysPerYear(lt.getMaxDaysPerYear());
        return response;
    }

    private LeaveRequestResponse mapToRequestResponse(LeaveRequest req) {
        LeaveRequestResponse response = new LeaveRequestResponse();
        response.setId(req.getId());
        response.setStartDate(req.getStartDate());
        response.setEndDate(req.getEndDate());
        response.setTotalDays(req.getTotalDays());
        response.setReason(req.getReason());
        response.setStatus(req.getStatus());
        response.setRejectionReason(req.getRejectionReason());
        response.setCreatedAt(req.getCreatedAt());

        if (req.getEmployee() != null) {
            response.setEmployeeId(req.getEmployee().getId());
            response.setEmployeeCode(req.getEmployee().getEmployeeCode());
            response.setEmployeeName(req.getEmployee().getFirstName() + " " + req.getEmployee().getLastName());
        }

        if (req.getLeaveType() != null) {
            response.setLeaveTypeId(req.getLeaveType().getId());
            response.setLeaveTypeName(req.getLeaveType().getName());
            response.setIsPaid(req.getLeaveType().getIsPaid());
        } else {
            response.setIsPaid(true);
        }

        return response;
    }

    private LeaveBalanceResponse mapToBalanceResponse(LeaveBalance bal) {
        LeaveBalanceResponse response = new LeaveBalanceResponse();
        response.setId(bal.getId());
        response.setYear(bal.getYear());
        response.setTotalDays(bal.getTotalDays());
        response.setUsedDays(bal.getUsedDays());
        response.setBalanceDays(bal.getBalanceDays());

        if (bal.getEmployee() != null) {
            response.setEmployeeId(bal.getEmployee().getId());
        }
        if (bal.getLeaveType() != null) {
            response.setLeaveTypeId(bal.getLeaveType().getId());
            response.setLeaveTypeName(bal.getLeaveType().getName());
        }
        return response;
    }
}
