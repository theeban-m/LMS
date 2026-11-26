package com.lms.entity;

import com.lms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "payroll_details",
       uniqueConstraints = {@UniqueConstraint(columnNames = {"payroll_run_id", "employee_id"})})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollDetail extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary;

    @Column(name = "hra", nullable = false, precision = 12, scale = 2)
    private BigDecimal hra;

    @Column(name = "allowances", nullable = false, precision = 12, scale = 2)
    private BigDecimal allowances;

    @Column(name = "gross_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossSalary;

    @Builder.Default
    @Column(name = "unpaid_leave_days", nullable = false)
    private Integer unpaidLeaveDays = 0;

    @Builder.Default
    @Column(name = "unpaid_leave_deduction", nullable = false, precision = 12, scale = 2)
    private BigDecimal unpaidLeaveDeduction = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "standard_deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal standardDeductions = BigDecimal.ZERO;

    @Column(name = "total_deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalDeductions;

    @Column(name = "net_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal netSalary;

    @OneToMany(mappedBy = "payrollDetail", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PayrollDeduction> deductions = new ArrayList<>();
}

