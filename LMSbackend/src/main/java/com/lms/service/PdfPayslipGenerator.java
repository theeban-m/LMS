package com.lms.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lms.entity.PayrollDetail;
import com.lms.entity.Payslip;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class PdfPayslipGenerator {

    public byte[] generatePayslipPdf(Payslip payslip) {
        PayrollDetail detail = payslip.getPayrollDetail();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, outputStream);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY);
        Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA, 12, Color.GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
        Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
        Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
        Font netPayFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new Color(16, 124, 65));

        Paragraph title = new Paragraph("LMS PAYROLL MANAGEMENT SYSTEM", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        Paragraph subTitle = new Paragraph("Salary Payslip - " + detail.getPayrollRun().getPayrollMonth() +
                "/" + detail.getPayrollRun().getPayrollYear(), subTitleFont);
        subTitle.setAlignment(Element.ALIGN_CENTER);
        subTitle.setSpacingAfter(15);
        document.add(subTitle);

        PdfPTable empTable = new PdfPTable(4);
        empTable.setWidthPercentage(100);
        empTable.setSpacingAfter(15);

        addCell(empTable, "Payslip No:", boldFont, Color.LIGHT_GRAY);
        addCell(empTable, payslip.getPayslipNumber(), regularFont, Color.WHITE);
        addCell(empTable, "Employee Code:", boldFont, Color.LIGHT_GRAY);
        addCell(empTable, payslip.getEmployee().getEmployeeCode(), regularFont, Color.WHITE);

        addCell(empTable, "Employee Name:", boldFont, Color.LIGHT_GRAY);
        addCell(empTable, payslip.getEmployee().getFirstName() + " " + payslip.getEmployee().getLastName(), regularFont, Color.WHITE);
        addCell(empTable, "Email:", boldFont, Color.LIGHT_GRAY);
        addCell(empTable, payslip.getEmployee().getEmail(), regularFont, Color.WHITE);

        String deptName = "N/A";
        if (payslip.getEmployee().getDepartment() != null) {
            deptName = payslip.getEmployee().getDepartment().getName();
        }
        String desigTitle = "N/A";
        if (payslip.getEmployee().getDesignation() != null) {
            desigTitle = payslip.getEmployee().getDesignation().getTitle();
        }

        addCell(empTable, "Department:", boldFont, Color.LIGHT_GRAY);
        addCell(empTable, deptName, regularFont, Color.WHITE);
        addCell(empTable, "Designation:", boldFont, Color.LIGHT_GRAY);
        addCell(empTable, desigTitle, regularFont, Color.WHITE);

        document.add(empTable);

        PdfPTable salTable = new PdfPTable(4);
        salTable.setWidthPercentage(100);
        salTable.setSpacingAfter(15);

        PdfPCell earnHead = new PdfPCell(new Phrase("Earnings", headerFont));
        earnHead.setBackgroundColor(new Color(30, 144, 255));
        earnHead.setColspan(2);
        earnHead.setPadding(6);
        salTable.addCell(earnHead);

        PdfPCell dedHead = new PdfPCell(new Phrase("Deductions", headerFont));
        dedHead.setBackgroundColor(new Color(220, 20, 60));
        dedHead.setColspan(2);
        dedHead.setPadding(6);
        salTable.addCell(dedHead);

        addCell(salTable, "Basic Salary", regularFont, Color.WHITE);
        addCell(salTable, formatAmount(detail.getBasicSalary()), regularFont, Color.WHITE);
        addCell(salTable, "Standard Deductions", regularFont, Color.WHITE);
        addCell(salTable, formatAmount(detail.getStandardDeductions()), regularFont, Color.WHITE);

        addCell(salTable, "HRA", regularFont, Color.WHITE);
        addCell(salTable, formatAmount(detail.getHra()), regularFont, Color.WHITE);
        addCell(salTable, "Loss of Pay (" + detail.getUnpaidLeaveDays() + " days)", regularFont, Color.WHITE);
        addCell(salTable, formatAmount(detail.getUnpaidLeaveDeduction()), regularFont, Color.WHITE);

        addCell(salTable, "Allowances", regularFont, Color.WHITE);
        addCell(salTable, formatAmount(detail.getAllowances()), regularFont, Color.WHITE);
        addCell(salTable, "-", regularFont, Color.WHITE);
        addCell(salTable, "-", regularFont, Color.WHITE);

        addCell(salTable, "Total Gross Salary", boldFont, new Color(240, 248, 255));
        addCell(salTable, formatAmount(detail.getGrossSalary()), boldFont, new Color(240, 248, 255));
        addCell(salTable, "Total Deductions", boldFont, new Color(255, 240, 245));
        addCell(salTable, formatAmount(detail.getTotalDeductions()), boldFont, new Color(255, 240, 245));

        document.add(salTable);

        PdfPTable netTable = new PdfPTable(1);
        netTable.setWidthPercentage(100);
        netTable.setSpacingAfter(20);

        PdfPCell netCell = new PdfPCell(new Phrase("NET PAYABLE SALARY: " + formatAmount(detail.getNetSalary()), netPayFont));
        netCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        netCell.setPadding(10);
        netCell.setBackgroundColor(new Color(230, 245, 230));
        netCell.setBorderColor(new Color(16, 124, 65));
        netTable.addCell(netCell);

        document.add(netTable);

        Paragraph footer = new Paragraph("Note: This is a system-generated payslip from the LMS Payroll module and does not require a physical signature.",
                FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, Color.GRAY));
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);

        document.close();
        return outputStream.toByteArray();
    }

    private void addCell(PdfPTable table, String text, Font font, Color bgColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setBackgroundColor(bgColor);
        table.addCell(cell);
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "INR 0.00";
        }
        return "INR " + amount.setScale(2, RoundingMode.HALF_UP).toString();
    }
}
