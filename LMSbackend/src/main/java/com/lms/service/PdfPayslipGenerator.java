package com.lms.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import com.lms.entity.Employee;
import com.lms.entity.PayrollDetail;
import com.lms.entity.PayrollRun;
import com.lms.entity.Payslip;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

@Component
public class PdfPayslipGenerator {

    private static final String COMPANY_NAME = "Priority Systems Pvt Ltd";
    private static final String COMPANY_ADDRESS = "3rd Floor, Damodaran Towers, Tiruppattur - 635601, Tamil Nadu, India";
    private static final String COMPANY_TAGLINE = "Learn · Manage · Grow";
    private static final String HR_EMAIL = "hr@lms.com";

    // Blue-only palette
    private static final Color BLUE_DARK = new Color(30, 58, 138);      // #1E3A8A
    private static final Color BLUE_PRIMARY = new Color(37, 99, 235);   // #2563EB
    private static final Color BLUE_SOFT = new Color(239, 246, 255);    // #EFF6FF
    private static final Color BLUE_TINT = new Color(219, 234, 254);    // #DBEAFE
    private static final Color BLUE_BORDER = new Color(191, 219, 254);  // #BFDBFE
    private static final Color TEXT_PRIMARY = new Color(15, 23, 42);    // #0F172A
    private static final Color TEXT_MUTED = new Color(71, 85, 105);     // #475569

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public byte[] generatePayslipPdf(Payslip payslip) {
        PayrollDetail detail = payslip.getPayrollDetail();
        PayrollRun run = detail.getPayrollRun();
        Employee emp = payslip.getEmployee();

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 32, 32, 32, 32);
        PdfWriter writer = PdfWriter.getInstance(document, outputStream);
        document.open();

        // Fonts
        Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, BLUE_DARK);
        Font taglineFont = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, TEXT_MUTED);
        Font companyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, TEXT_PRIMARY);
        Font addressFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, TEXT_MUTED);
        Font badgeTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, BLUE_DARK);
        Font badgeSubFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, TEXT_MUTED);

        Font empNameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, TEXT_PRIMARY);
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, TEXT_MUTED);
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, TEXT_PRIMARY);

        Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE);
        Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_PRIMARY);
        Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, BLUE_DARK);

        Font netLabelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.WHITE);
        Font netAmountFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, Color.WHITE);
        Font netWordsFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, BLUE_TINT);

        Font infoTitleFont = FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED);
        Font infoValueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, TEXT_PRIMARY);
        Font notesTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, BLUE_DARK);
        Font notesTextFont = FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED);
        Font signOffFont = FontFactory.getFont(FontFactory.HELVETICA_BOLDOBLIQUE, 13, BLUE_PRIMARY);

        // 1. Header: Logo + Company Address + Payslip Period Badge
        PdfPTable headerTable = new PdfPTable(3);
        headerTable.setWidthPercentage(100);
        headerTable.setWidths(new float[]{14f, 54f, 32f});
        headerTable.setSpacingAfter(8);

        PdfPCell logoCell = new PdfPCell();
        logoCell.setBorder(Rectangle.NO_BORDER);
        logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        logoCell.setPadding(0);
        logoCell.setPaddingRight(6);
        Image logoImg = loadLogoImage();
        if (logoImg != null) {
            logoImg.scaleToFit(130f, 62f);
            logoCell.addElement(logoImg);
        } else {
            logoCell.addElement(new Paragraph("LMS", brandFont));
            logoCell.addElement(new Paragraph(COMPANY_TAGLINE, taglineFont));
        }
        headerTable.addCell(logoCell);

        PdfPCell companyCell = new PdfPCell();
        companyCell.setBorder(Rectangle.LEFT);
        companyCell.setBorderColorLeft(BLUE_BORDER);
        companyCell.setBorderWidthLeft(1f);
        companyCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        companyCell.setPaddingLeft(10);
        companyCell.setPaddingTop(4);
        companyCell.setPaddingBottom(4);
        companyCell.addElement(new Paragraph(COMPANY_NAME, companyFont));
        companyCell.addElement(new Paragraph(COMPANY_ADDRESS, addressFont));
        headerTable.addCell(companyCell);

        String monthYear = formatMonthYear(run.getPayrollMonth(), run.getPayrollYear());
        PdfPCell badgeCell = new PdfPCell();
        badgeCell.setBackgroundColor(BLUE_SOFT);
        badgeCell.setBorderColor(BLUE_BORDER);
        badgeCell.setBorderWidth(0.75f);
        badgeCell.setPadding(8);
        badgeCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph pTitle = new Paragraph("Payslip", badgeTitleFont);
        pTitle.setAlignment(Element.ALIGN_CENTER);
        Paragraph pSub = new Paragraph("For the Month of " + monthYear, badgeSubFont);
        pSub.setAlignment(Element.ALIGN_CENTER);
        badgeCell.addElement(pTitle);
        badgeCell.addElement(pSub);
        headerTable.addCell(badgeCell);

        document.add(headerTable);

        // Blue accent divider
        PdfPTable divider = new PdfPTable(1);
        divider.setWidthPercentage(100);
        divider.setSpacingAfter(12);
        PdfPCell divCell = new PdfPCell();
        divCell.setFixedHeight(2f);
        divCell.setBackgroundColor(BLUE_PRIMARY);
        divCell.setBorder(Rectangle.NO_BORDER);
        divider.addCell(divCell);
        document.add(divider);

        // 2. Employee Details Card
        PdfPTable empCard = new PdfPTable(1);
        empCard.setWidthPercentage(100);
        empCard.setSpacingAfter(14);

        String fullName = emp.getFirstName() + " " + emp.getLastName();
        String deptName = emp.getDepartment() != null ? emp.getDepartment().getName() : "N/A";
        String desigTitle = emp.getDesignation() != null ? emp.getDesignation().getTitle() : "N/A";

        PdfPCell empLeftCell = new PdfPCell();
        empLeftCell.setBorderColor(BLUE_BORDER);
        empLeftCell.setBorderWidth(0.75f);
        empLeftCell.setBackgroundColor(Color.WHITE);
        empLeftCell.setPadding(12);
        empLeftCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph namePara = new Paragraph(fullName, empNameFont);
        namePara.setSpacingAfter(4);
        empLeftCell.addElement(namePara);
        empLeftCell.addElement(buildKeyValueTable(
                new String[][]{
                        {"Employee ID", emp.getEmployeeCode()},
                        {"Designation", desigTitle},
                        {"Department", deptName}
                },
                labelFont, valueFont
        ));
        empCard.addCell(empLeftCell);

        document.add(empCard);

        // 3. Side-by-Side Earnings & Deductions Tables (Blue only)
        PdfPTable dualTable = new PdfPTable(3);
        dualTable.setWidthPercentage(100);
        dualTable.setWidths(new float[]{48.5f, 3f, 48.5f});
        dualTable.setSpacingAfter(14);

        PdfPCell earnContainer = new PdfPCell(buildSalarySideTable(
                "Earnings",
                new String[][]{
                        {"Basic Salary", formatAmount(detail.getBasicSalary())},
                        {"HRA", formatAmount(detail.getHra())},
                        {"Allowances", formatAmount(detail.getAllowances())}
                },
                "Total Earnings",
                formatAmount(detail.getGrossSalary()),
                tableHeaderFont, regularFont, totalFont
        ));
        earnContainer.setBorder(Rectangle.NO_BORDER);
        earnContainer.setPadding(0);
        dualTable.addCell(earnContainer);

        PdfPCell gapCell = new PdfPCell();
        gapCell.setBorder(Rectangle.NO_BORDER);
        dualTable.addCell(gapCell);

        PdfPCell dedContainer = new PdfPCell(buildSalarySideTable(
                "Deductions",
                new String[][]{
                        {"Standard Deductions", formatAmount(detail.getStandardDeductions())},
                        {"Loss of Pay (" + detail.getUnpaidLeaveDays() + " days)", formatAmount(detail.getUnpaidLeaveDeduction())},
                        {" ", " "}
                },
                "Total Deductions",
                formatAmount(detail.getTotalDeductions()),
                tableHeaderFont, regularFont, totalFont
        ));
        dedContainer.setBorder(Rectangle.NO_BORDER);
        dedContainer.setPadding(0);
        dualTable.addCell(dedContainer);

        document.add(dualTable);

        // 4. Net Salary Banner (Blue)
        PdfPTable netBanner = new PdfPTable(2);
        netBanner.setWidthPercentage(100);
        netBanner.setWidths(new float[]{40f, 60f});
        netBanner.setSpacingAfter(14);

        PdfPCell netLeft = new PdfPCell(new Phrase("Net Salary", netLabelFont));
        netLeft.setBackgroundColor(BLUE_DARK);
        netLeft.setBorder(Rectangle.NO_BORDER);
        netLeft.setPadding(12);
        netLeft.setVerticalAlignment(Element.ALIGN_MIDDLE);
        netBanner.addCell(netLeft);

        PdfPCell netRight = new PdfPCell();
        netRight.setBackgroundColor(BLUE_DARK);
        netRight.setBorder(Rectangle.NO_BORDER);
        netRight.setPadding(12);
        netRight.setHorizontalAlignment(Element.ALIGN_RIGHT);
        netRight.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph netAmtPara = new Paragraph(formatAmount(detail.getNetSalary()), netAmountFont);
        netAmtPara.setAlignment(Element.ALIGN_RIGHT);
        Paragraph netWordsPara = new Paragraph("(" + amountInWords(detail.getNetSalary()) + ")", netWordsFont);
        netWordsPara.setAlignment(Element.ALIGN_RIGHT);
        netRight.addElement(netAmtPara);
        netRight.addElement(netWordsPara);
        netBanner.addCell(netRight);

        document.add(netBanner);

        // 5. Bottom Info Strip (Pay Date, Payslip No, Payment Mode, Status)
        LocalDate payDate = run.getApprovedAt() != null
                ? run.getApprovedAt().toLocalDate()
                : payslip.getGeneratedAt().toLocalDate();

        PdfPTable infoStrip = new PdfPTable(4);
        infoStrip.setWidthPercentage(100);
        infoStrip.setSpacingAfter(14);

        addInfoStripCell(infoStrip, "Pay Date", payDate.format(DATE_FMT), infoTitleFont, infoValueFont);
        addInfoStripCell(infoStrip, "Payslip No", payslip.getPayslipNumber(), infoTitleFont, infoValueFont);
        addInfoStripCell(infoStrip, "Payment Mode", "Bank Transfer", infoTitleFont, infoValueFont);
        addInfoStripCell(infoStrip, "Status", "Paid", infoTitleFont, infoValueFont);

        document.add(infoStrip);

        document.close();
        return outputStream.toByteArray();
    }

    private Image loadLogoImage() {
        try (InputStream is = new ClassPathResource("prioritysystems.png").getInputStream()) {
            return Image.getInstance(is.readAllBytes());
        } catch (Exception e) {
            return null;
        }
    }

    private Image createAvatarImage(PdfWriter writer, float size) {
        try {
            PdfContentByte cb = writer.getDirectContent();
            PdfTemplate template = cb.createTemplate(size, size);
            float cx = size / 2f;
            float cy = size / 2f;

            // Outer soft blue circle
            template.setColorFill(BLUE_TINT);
            template.circle(cx, cy, size * 0.46f);
            template.fill();

            // Person head
            template.setColorFill(BLUE_DARK);
            template.circle(cx, cy + size * 0.12f, size * 0.14f);
            template.fill();

            // Person shoulders arc
            template.moveTo(cx - size * 0.25f, cy - size * 0.24f);
            template.curveTo(
                    cx - size * 0.25f, cy - size * 0.04f,
                    cx + size * 0.25f, cy - size * 0.04f,
                    cx + size * 0.25f, cy - size * 0.24f
            );
            template.closePathFillStroke();

            return Image.getInstance(template);
        } catch (Exception e) {
            return null;
        }
    }

    private PdfPTable buildKeyValueTable(String[][] rows, Font labelFont, Font valueFont) throws DocumentException {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        t.setWidths(new float[]{38f, 62f});
        for (String[] row : rows) {
            PdfPCell k = new PdfPCell(new Phrase(row[0] + " :", labelFont));
            k.setBorder(Rectangle.NO_BORDER);
            k.setPadding(2);
            t.addCell(k);

            PdfPCell v = new PdfPCell(new Phrase(row[1], valueFont));
            v.setBorder(Rectangle.NO_BORDER);
            v.setPadding(2);
            t.addCell(v);
        }
        return t;
    }

    private PdfPTable buildSalarySideTable(
            String title,
            String[][] rows,
            String totalLabel,
            String totalValue,
            Font headerFont,
            Font regularFont,
            Font totalFont
    ) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{62f, 38f});

        PdfPCell h1 = new PdfPCell(new Phrase(title, headerFont));
        h1.setBackgroundColor(BLUE_DARK);
        h1.setBorderColor(BLUE_DARK);
        h1.setPadding(7);
        table.addCell(h1);

        PdfPCell h2 = new PdfPCell(new Phrase("Amount (INR)", headerFont));
        h2.setBackgroundColor(BLUE_DARK);
        h2.setBorderColor(BLUE_DARK);
        h2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        h2.setPadding(7);
        table.addCell(h2);

        for (String[] row : rows) {
            PdfPCell c1 = new PdfPCell(new Phrase(row[0], regularFont));
            c1.setBorderColor(BLUE_BORDER);
            c1.setPadding(6);
            table.addCell(c1);

            PdfPCell c2 = new PdfPCell(new Phrase(row[1], regularFont));
            c2.setBorderColor(BLUE_BORDER);
            c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            c2.setPadding(6);
            table.addCell(c2);
        }

        PdfPCell t1 = new PdfPCell(new Phrase(totalLabel, totalFont));
        t1.setBackgroundColor(BLUE_SOFT);
        t1.setBorderColor(BLUE_BORDER);
        t1.setPadding(7);
        table.addCell(t1);

        PdfPCell t2 = new PdfPCell(new Phrase(totalValue, totalFont));
        t2.setBackgroundColor(BLUE_SOFT);
        t2.setBorderColor(BLUE_BORDER);
        t2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t2.setPadding(7);
        table.addCell(t2);

        return table;
    }

    private void addInfoStripCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BLUE_BORDER);
        cell.setBorderWidth(0.75f);
        cell.setPadding(8);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valueFont));
        table.addCell(cell);
    }

    private String formatMonthYear(Integer month, Integer year) {
        if (month == null || year == null) {
            return "";
        }
        String monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return monthName + " " + year;
    }

    private String formatAmount(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        DecimalFormat df = new DecimalFormat("#,##0.00");
        return "INR " + df.format(safe);
    }

    private String amountInWords(BigDecimal amount) {
        if (amount == null) {
            return "Rupees Zero Only";
        }
        long whole = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        if (whole == 0) {
            return "Rupees Zero Only";
        }
        return "Rupees " + convertNumberToWords(whole) + " Only";
    }

    private String convertNumberToWords(long n) {
        if (n < 0) {
            return "Minus " + convertNumberToWords(-n);
        }
        String[] units = {
                "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
                "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
                "Seventeen", "Eighteen", "Nineteen"
        };
        String[] tens = {
                "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
        };

        if (n < 20) return units[(int) n];
        if (n < 100) return tens[(int) (n / 10)] + (n % 10 != 0 ? " " + units[(int) (n % 10)] : "");
        if (n < 1000) return units[(int) (n / 100)] + " Hundred" + (n % 100 != 0 ? " " + convertNumberToWords(n % 100) : "");
        if (n < 100000) return convertNumberToWords(n / 1000) + " Thousand" + (n % 1000 != 0 ? " " + convertNumberToWords(n % 1000) : "");
        if (n < 10000000) return convertNumberToWords(n / 100000) + " Lakh" + (n % 100000 != 0 ? " " + convertNumberToWords(n % 100000) : "");
        return convertNumberToWords(n / 10000000) + " Crore" + (n % 10000000 != 0 ? " " + convertNumberToWords(n % 10000000) : "");
    }
}
