package com.lms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollRunDetailResponse {

    private PayrollRunResponse payrollRun;
    private List<PayrollDetailResponse> employeePayrollDetails;
}

