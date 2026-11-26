package com.lms.service;

import com.lms.dto.PayslipResponse;
import com.lms.entity.Employee;
import com.lms.entity.PayrollDetail;
import com.lms.entity.PayrollRun;
import com.lms.entity.Payslip;
import com.lms.repository.PayslipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayslipServiceTest {

    @Mock
    private PayslipRepository payslipRepository;
    @Mock
    private EmployeeService employeeService;
    @Mock
    private PdfPayslipGenerator pdfPayslipGenerator;

    @InjectMocks
    private PayslipService payslipService;

    private Payslip payslip;
    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .id(1L)
                .employeeCode("EMP001")
                .firstName("Sarah")
                .lastName("Connor")
                .build();

        PayrollRun run = PayrollRun.builder()
                .id(10L)
                .payrollMonth(11)
                .payrollYear(2026)
                .build();

        PayrollDetail detail = PayrollDetail.builder()
                .id(200L)
                .payrollRun(run)
                .employee(employee)
                .basicSalary(new BigDecimal("35000.00"))
                .hra(new BigDecimal("12000.00"))
                .allowances(new BigDecimal("3000.00"))
                .grossSalary(new BigDecimal("50000.00"))
                .unpaidLeaveDays(0)
                .unpaidLeaveDeduction(BigDecimal.ZERO)
                .standardDeductions(new BigDecimal("2500.00"))
                .totalDeductions(new BigDecimal("2500.00"))
                .netSalary(new BigDecimal("47500.00"))
                .build();

        payslip = Payslip.builder()
                .id(100L)
                .payslipNumber("PAY-2026-11-EMP001")
                .employee(employee)
                .payrollDetail(detail)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should retrieve payslip history for employee")
    void testGetPayslipHistory() {
        when(employeeService.getEmployeeEntityById(1L)).thenReturn(employee);
        when(payslipRepository.findByEmployeeIdOrderByGeneratedAtDesc(1L)).thenReturn(List.of(payslip));

        List<PayslipResponse> responses = payslipService.getPayslipHistoryByEmployeeId(1L);

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals("PAY-2026-11-EMP001", responses.get(0).getPayslipNumber());
        assertEquals(new BigDecimal("47500.00"), responses.get(0).getNetSalary());
    }

    @Test
    @DisplayName("Should generate PDF byte array for download")
    void testGeneratePdfPayslip() {
        when(payslipRepository.findById(100L)).thenReturn(Optional.of(payslip));
        when(pdfPayslipGenerator.generatePayslipPdf(payslip)).thenReturn(new byte[]{1, 2, 3, 4});

        byte[] pdfBytes = payslipService.generatePayslipPdf(100L);

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 0);
        verify(pdfPayslipGenerator, times(1)).generatePayslipPdf(payslip);
    }
}

