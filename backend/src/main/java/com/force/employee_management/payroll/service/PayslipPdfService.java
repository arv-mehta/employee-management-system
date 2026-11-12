package com.force.employee_management.payroll.service;

import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.payroll.dto.PayslipComponentSnapshot;
import com.force.employee_management.payroll.dto.PayslipResponse;
import org.librepdf.openpdf.fonts.Liberation;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.ExceptionConverter;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class PayslipPdfService {
    private static final Logger log = LoggerFactory.getLogger(PayslipPdfService.class);

    public byte[] generate(PayslipResponse slip) {
        if (slip.finalizedAt() == null || slip.employer() == null) {
            throw new BusinessException("Only complete finalized payslips can be exported");
        }
        try {
            Font font = Liberation.SANS.create(10);
            checkCharacters(font, value(slip.employer().companyName()));
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(document, output);
            document.open();
            try {
                var employer = slip.employer();
                var employee = slip.employee();
                var period = slip.payPeriod();
                text(document, font, employer.companyName());
                text(document, font, employer.registeredAddress());
                text(document, font, employer.city() + ", " + employer.state() + " " + employer.pinCode());
                text(document, font, "Contact: " + value(employer.contactEmail()) + " / " + value(employer.contactPhone()));
                text(document, font, "PAYSLIP - " + periodLabel(slip));
                text(document, font, "Reference: " + slip.payslipId());
                text(document, font, "Employee: " + employee.fullName() + " (" + employee.employeeCode() + ")");
                text(document, font, "Designation: " + employee.designation() + " | Department: " + employee.department());
                text(document, font, "Joined: " + employee.dateOfJoining() + " | Location: " + value(employee.workLocation()));
                text(document, font, "Salary type: " + value(employee.salaryType()));
                text(document, font, "Period: " + period.periodStart() + " to " + period.periodEnd()
                        + " | Payout date: " + period.payoutDate());
                text(document, font, "Policy days: " + period.totalDays() + " | Paid: " + period.paidDays()
                        + " | Loss of pay: " + period.lossOfPayDays());
                var attendance = period.attendance();
                text(document, font, "Attendance - Present: " + attendance.presentDays() + " | Half days: "
                        + attendance.halfDays() + " | Absent: " + attendance.absentDays());
                text(document, font, "Attendance leave: " + attendance.attendanceLeaveDays() + " | Holidays: "
                        + attendance.holidayDays() + " | Approved leave: " + attendance.approvedLeaveDays());
                text(document, font, "Bank: " + value(employee.bankName()) + " | Account: " + value(employee.maskedAccountNumber()));
                text(document, font, "IFSC: " + value(employee.maskedIfscCode()) + " | PAN: " + value(employee.maskedPan()));
                text(document, font, "UAN: " + value(employee.maskedUan()) + " | ESIC: " + value(employee.maskedEsic()));
                components(document, font, "Earnings", slip.earnings(), slip.currency());
                components(document, font, "Employee deductions", slip.deductions(), slip.currency());
                components(document, font, "Employer contributions (not deducted from net pay)",
                        slip.employerContributions(), slip.currency());
                text(document, font, "Gross earnings: " + money(slip.grossEarnings(), slip.currency()));
                text(document, font, "Total deductions: " + money(slip.totalDeductions(), slip.currency()));
                text(document, font, "Net payable: " + money(slip.netPayableAmount(), slip.currency()));
                text(document, font, "Employer contributions total: " + money(slip.employerContributionsTotal(), slip.currency()));
                text(document, font, slip.netPayableInWords());
                text(document, font, "Finalized: " + slip.finalizedAt());
                text(document, font, "Confidential salary statement. This payslip is not confirmation of a bank transfer.");
            } finally {
                document.close();
            }
            return output.toByteArray();
        } catch (IOException | DocumentException | ExceptionConverter exception) {
            log.error("Payslip PDF generation failed for payslip {}", slip.id(), exception);
            throw new BusinessException("Could not generate the payslip PDF");
        }
    }

    public String filename(PayslipResponse slip) {
        return "payslip-" + slip.payPeriod().year() + "-" + String.format(Locale.ROOT, "%02d", slip.payPeriod().month())
                + "-" + slip.id() + ".pdf";
    }

    static String periodLabel(PayslipResponse slip) {
        return YearMonth.of(slip.payPeriod().year(), slip.payPeriod().month())
                .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
    }

    static String money(BigDecimal amount, String currency) {
        return currency + " " + amount.setScale(2).toPlainString();
    }

    private void components(Document document, Font font, String heading,
                            List<PayslipComponentSnapshot> components, String currency) {
        text(document, font, heading);
        PdfPTable table = new PdfPTable(new float[]{3, 1});
        table.setWidthPercentage(100);
        table.setSplitLate(false);
        table.setHeaderRows(1);
        cell(table, font, "Component");
        cell(table, font, "Amount (" + currency + ")");
        for (PayslipComponentSnapshot component : components) {
            cell(table, font, component.label());
            cell(table, font, component.amount().setScale(2).toPlainString());
        }
        document.add(table);
    }

    private void cell(PdfPTable table, Font font, String text) {
        checkCharacters(font, text);
        PdfPCell cell = new PdfPCell(new Paragraph(text, font));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void text(Document document, Font font, String text) {
        String content = value(text);
        checkCharacters(font, content);
        Paragraph paragraph = new Paragraph(content, font);
        paragraph.setSpacingAfter(6);
        document.add(paragraph);
    }

    private void checkCharacters(Font font, String text) {
        if (text.codePoints().anyMatch(code -> code != '\n' && code != '\r' && !font.getBaseFont().charExists(code))) {
            log.warn("Payslip PDF contains characters unsupported by the bundled font");
            throw new BusinessException("The payslip contains characters unsupported by the PDF font; contact payroll support");
        }
    }

    private static String value(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
