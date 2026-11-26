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

        LeaveType leaveType = LeaveType.builder()
                .name(request.getName().trim().toUpperCase())
                .description(request.getDescription())
                .isPaid(request.getIsPaid())
                .maxDaysPerYear(request.getMaxDaysPerYear())
                .build();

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
        return leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found with id: " + id));
    }

    public LeaveRequestResponse applyLeave(ApplyLeaveRequest request) {
        Employee employee = employeeService.getEmployeeEntityById(request.getEmployeeId());
        LeaveType leaveType = getLeaveTypeEntityById(request.getLeaveTypeId());

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BadRequestException("Leave start date cannot be after end date");
        }

        int totalDays = (int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1;
        int requestYear = request.getStartDate().getYear();

        if (Boolean.TRUE.equals(leaveType.getIsPaid())) {
            LeaveBalance balance = getOrCreateLeaveBalance(employee, leaveType, requestYear);
            if (balance.getBalanceDays() < totalDays) {
                throw new BadRequestException("Insufficient leave balance for " + leaveType.getName() +
                        ". Available: " + balance.getBalanceDays() + " days, requested: " + totalDays + " days.");
            }
        }

        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(leaveType)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(totalDays)
                .reason(request.getReason())
                .status(LeaveRequestStatus.PENDING)
                .build();

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        return mapToRequestResponse(saved);
    }

    public LeaveRequestResponse approveLeave(Long id) {
        LeaveRequest leave = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + id));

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
        LeaveRequest leave = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + id));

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
        int targetYear = (year != null) ? year : LocalDate.now().getYear();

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
                LocalDate overlapStart = req.getStartDate().isBefore(monthStart) ? monthStart : req.getStartDate();
                LocalDate overlapEnd = req.getEndDate().isAfter(monthEnd) ? monthEnd : req.getEndDate();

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

        int maxDays = leaveType.getMaxDaysPerYear() != null ? leaveType.getMaxDaysPerYear() : 0;
        LeaveBalance newBalance = LeaveBalance.builder()
                .employee(employee)
                .leaveType(leaveType)
                .year(year)
                .totalDays(maxDays)
                .usedDays(0)
                .balanceDays(maxDays)
                .build();
        return leaveBalanceRepository.save(newBalance);
    }

    private LeaveTypeResponse mapToTypeResponse(LeaveType lt) {
        return LeaveTypeResponse.builder()
                .id(lt.getId())
                .name(lt.getName())
                .description(lt.getDescription())
                .isPaid(lt.getIsPaid())
                .maxDaysPerYear(lt.getMaxDaysPerYear())
                .build();
    }

    private LeaveRequestResponse mapToRequestResponse(LeaveRequest req) {
        String empCode = req.getEmployee() != null ? req.getEmployee().getEmployeeCode() : null;
        String empName = req.getEmployee() != null ? (req.getEmployee().getFirstName() + " " + req.getEmployee().getLastName()) : null;
        Long typeId = req.getLeaveType() != null ? req.getLeaveType().getId() : null;
        String typeName = req.getLeaveType() != null ? req.getLeaveType().getName() : null;
        Boolean isPaid = req.getLeaveType() != null ? req.getLeaveType().getIsPaid() : true;

        return LeaveRequestResponse.builder()
                .id(req.getId())
                .employeeId(req.getEmployee() != null ? req.getEmployee().getId() : null)
                .employeeCode(empCode)
                .employeeName(empName)
                .leaveTypeId(typeId)
                .leaveTypeName(typeName)
                .isPaid(isPaid)
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .totalDays(req.getTotalDays())
                .reason(req.getReason())
                .status(req.getStatus())
                .rejectionReason(req.getRejectionReason())
                .createdAt(req.getCreatedAt())
                .build();
    }

    private LeaveBalanceResponse mapToBalanceResponse(LeaveBalance bal) {
        return LeaveBalanceResponse.builder()
                .id(bal.getId())
                .employeeId(bal.getEmployee() != null ? bal.getEmployee().getId() : null)
                .leaveTypeId(bal.getLeaveType() != null ? bal.getLeaveType().getId() : null)
                .leaveTypeName(bal.getLeaveType() != null ? bal.getLeaveType().getName() : null)
                .year(bal.getYear())
                .totalDays(bal.getTotalDays())
                .usedDays(bal.getUsedDays())
                .balanceDays(bal.getBalanceDays())
                .build();
    }
}

