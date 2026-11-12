package com.force.employee_management.payroll.service;

import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.payroll.dto.PayslipComponentSnapshot;
import com.force.employee_management.payroll.dto.PayslipResponse;
import org.librepdf.openpdf.fonts.Liberation;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.ExceptionConverter;
import org.openpdf.text.Font;
import org.openpdf.text.Element;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.ColumnText;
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
import java.awt.Color;

@Service
public class PayslipPdfService {
    private static final Logger log = LoggerFactory.getLogger(PayslipPdfService.class);
    private static final Color INK = new Color(28, 48, 69);
    private static final Color RULE = new Color(203, 213, 223);
    private static final Color TINT = new Color(240, 244, 248);

    public byte[] generate(PayslipResponse slip) {
        if (slip.finalizedAt() == null || slip.employer() == null) {
            throw new BusinessException("Only complete finalized payslips can be exported");
        }
        try {
            Font font = Liberation.SANS.create(9);
            Font bold = Liberation.SANS_BOLD.create(9);
            checkCharacters(font, value(slip.employer().companyName()));
            checkCharacters(font, value(slip.payslipId()));
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 32, 32, 30, 42);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter current, Document page) {
                    ColumnText.showTextAligned(current.getDirectContent(), Element.ALIGN_LEFT,
                            new Phrase("Confidential | " + slip.payslipId(), font), page.left(), 24, 0);
                    ColumnText.showTextAligned(current.getDirectContent(), Element.ALIGN_RIGHT,
                            new Phrase("Page " + current.getPageNumber(), font), page.right(), 24, 0);
                }
            });
            document.addTitle("Payslip - " + periodLabel(slip));
            document.addCreator("BuildTrack");
            document.open();
            try {
                var employer = slip.employer();
                var employee = slip.employee();
                var period = slip.payPeriod();
                Font title = Liberation.SANS_BOLD.create(17);
                title.setColor(INK);
                text(document, title, employer.companyName());
                text(document, font, employer.registeredAddress() + ", " + employer.city()
                        + ", " + employer.state() + " " + employer.pinCode());
                text(document, font, "Contact: " + value(employer.contactEmail()) + " | " + value(employer.contactPhone()));
                PdfPTable heading = table(1, 1);
                cell(heading, bold, "PAYSLIP | " + periodLabel(slip), false, TINT);
                cell(heading, font, "Reference: " + slip.payslipId(), true, TINT);
                document.add(heading);
                PdfPTable details = table(1, 1);
                detail(details, font, bold, "Employee", employee.fullName(), "Employee ID", employee.employeeCode());
                detail(details, font, bold, "Designation", employee.designation(), "Department", employee.department());
                detail(details, font, bold, "Date of joining", java.util.Objects.toString(employee.dateOfJoining(), "-"), "Work location", employee.workLocation());
                detail(details, font, bold, "Pay period", period.periodStart() + " to " + period.periodEnd(),
                        "Scheduled payout", java.util.Objects.toString(period.payoutDate(), "-"));
                detail(details, font, bold, "Salary type", employee.salaryType(), "Bank", employee.bankName());
                detail(details, font, bold, "Bank account", employee.maskedAccountNumber(), "IFSC", employee.maskedIfscCode());
                detail(details, font, bold, "PAN", employee.maskedPan(), "UAN / PF", employee.maskedUan());
                detail(details, font, bold, "ESIC", employee.maskedEsic(), "Currency", slip.currency());
                document.add(details);
                text(document, font, "Employer TAN: " + value(employer.tan()) + " | PAN: " + value(employer.pan()));
                text(document, font, "GSTIN: " + value(employer.gstin()) + " | CIN: " + value(employer.cin())
                        + " | PF registration: " + value(employer.pfEstablishmentCode()));
                PdfPTable days = table(1, 1, 1);
                cell(days, bold, "Policy days: " + period.totalDays(), false, TINT);
                cell(days, bold, "Paid days: " + period.paidDays(), false, TINT);
                cell(days, bold, "Loss-of-pay days: " + period.lossOfPayDays(), false, TINT);
                document.add(days);
                var attendance = period.attendance();
                text(document, font, "Attendance: Present " + attendance.presentDays() + " | Half days " + attendance.halfDays()
                        + " | Absent " + attendance.absentDays() + " | Leave " + attendance.attendanceLeaveDays()
                        + " | Holidays " + attendance.holidayDays() + " | Approved leave " + attendance.approvedLeaveDays());
                earningsAndDeductions(document, font, bold, slip);
                PdfPTable net = table(3, 1);
                net.setKeepTogether(true);
                cell(net, bold, "NET PAYABLE", false, TINT);
                cell(net, bold, money(slip.netPayableAmount(), slip.currency()), true, TINT);
                cell(net, font, slip.netPayableInWords(), false, TINT, 2);
                document.add(net);
                PdfPTable contributions = table(3, 1);
                contributions.setHeaderRows(1);
                cell(contributions, bold, "Employer contributions (not deducted from net pay)", false, TINT);
                cell(contributions, bold, "Amount (" + slip.currency() + ")", true, TINT);
                for (var component : slip.employerContributions()) {
                    cell(contributions, font, component.label(), false, Color.WHITE);
                    cell(contributions, font, number(component.amount()), true, Color.WHITE);
                }
                cell(contributions, bold, "Employer contributions total", false, TINT);
                cell(contributions, bold, money(slip.employerContributionsTotal(), slip.currency()), true, TINT);
                document.add(contributions);
                text(document, font, "Finalized: " + slip.finalizedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH)));
                text(document, font, "Computer-generated payslip. No signature is required. Confidential salary statement.");
                text(document, font, "This payslip is not confirmation of a bank transfer. Tax and statutory amounts reflect the "
                        + "employer-configured payroll policy, not an independent compliance determination.");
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

    private PdfPTable table(float... widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setSplitLate(false);
        table.setSpacingAfter(7);
        return table;
    }

    private void earningsAndDeductions(Document document, Font font, Font bold, PayslipResponse slip) {
        PdfPTable table = table(2.4f, 1, 2.4f, 1);
        table.setHeaderRows(1);
        cell(table, bold, "Earnings", false, TINT);
        cell(table, bold, "Amount (" + slip.currency() + ")", true, TINT);
        cell(table, bold, "Deductions", false, TINT);
        cell(table, bold, "Amount (" + slip.currency() + ")", true, TINT);
        int rows = Math.max(slip.earnings().size(), slip.deductions().size());
        for (int index = 0; index < rows; index++) {
            component(table, font, slip.earnings(), index);
            component(table, font, slip.deductions(), index);
        }
        cell(table, bold, "Gross earnings", false, TINT);
        cell(table, bold, money(slip.grossEarnings(), slip.currency()), true, TINT);
        cell(table, bold, "Total deductions", false, TINT);
        cell(table, bold, money(slip.totalDeductions(), slip.currency()), true, TINT);
        document.add(table);
    }

    private void component(PdfPTable table, Font font, List<PayslipComponentSnapshot> components, int index) {
        if (index >= components.size()) {
            cell(table, font, "", false, Color.WHITE);
            cell(table, font, "", true, Color.WHITE);
        } else {
            cell(table, font, components.get(index).label(), false, Color.WHITE);
            cell(table, font, number(components.get(index).amount()), true, Color.WHITE);
        }
    }

    private void detail(PdfPTable table, Font font, Font bold, String leftLabel, String left,
                        String rightLabel, String right) {
        detailCell(table, font, bold, leftLabel, left);
        detailCell(table, font, bold, rightLabel, right);
    }

    private void detailCell(PdfPTable table, Font font, Font bold, String label, String content) {
        checkCharacters(font, value(content));
        Phrase phrase = new Phrase(label + ": ", font);
        phrase.add(new Phrase(value(content), bold));
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(4);
        table.addCell(cell);
    }

    private void cell(PdfPTable table, Font font, String text, boolean right, Color background) {
        cell(table, font, text, right, background, 1);
    }

    private void cell(PdfPTable table, Font font, String text, boolean right, Color background, int colspan) {
        checkCharacters(font, text);
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(4);
        cell.setBorderColor(RULE);
        cell.setBorderWidth(0.5f);
        cell.setBackgroundColor(background);
        cell.setHorizontalAlignment(right ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        cell.setColspan(colspan);
        table.addCell(cell);
    }

    private String number(BigDecimal amount) {
        return String.format(Locale.forLanguageTag("en-IN"), "%,.2f", amount);
    }

    private void text(Document document, Font font, String text) {
        String content = value(text);
        checkCharacters(font, content);
        Paragraph paragraph = new Paragraph(content, font);
        paragraph.setSpacingAfter(4);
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
