package com.lms.entity;

import com.lms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll_deductions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollDeduction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payroll_detail_id", nullable = false)
    private PayrollDetail payrollDetail;

    @Column(name = "deduction_name", nullable = false, length = 100)
    private String deductionName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
}

