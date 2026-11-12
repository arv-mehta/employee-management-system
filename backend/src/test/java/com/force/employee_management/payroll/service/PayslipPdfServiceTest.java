package com.force.employee_management.payroll.service;

import com.force.employee_management.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.time.LocalDateTime;
import java.util.Collections;
import com.force.employee_management.payroll.entity.SalaryComponentCode;

import static org.junit.jupiter.api.Assertions.*;

class PayslipPdfServiceTest {
    private final PayslipPdfService service = new PayslipPdfService();

    @Test
    void rendersSnapshotFieldsAmountsAndMaskedIdentifiers() throws Exception {
        byte[] bytes = service.generate(PayslipTestData.slip());
        assertEquals("%PDF-", new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII));
        try (PdfReader reader = new PdfReader(bytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) text.append(extractor.getTextFromPage(page));
            for (String expected : new String[]{"Demo Employer", "EMP001", "Demo Employee", "November 2026",
                    "Basic pay", "Employee PF", "Employer PF", "INR 30000.00", "INR 27000.00",
                    "INR 3000.00", "Rupees Twenty seven thousand Only", "******1234", "2026-11-30",
                    "not confirmation of a bank transfer"}) {
                assertTrue(text.toString().contains(expected), expected);
            }
        }
        assertEquals("payslip-2026-11-44.pdf", service.filename(PayslipTestData.slip()));
    }

    @Test
    void wrapsLongTextAndRepeatsTablesAcrossPages() throws Exception {
        var slip = PayslipTestData.slip("Demo Employer " + "Long company name ".repeat(50),
                Collections.nCopies(100, PayslipTestData.slip().earnings().getFirst()), LocalDateTime.now());
        try (PdfReader reader = new PdfReader(service.generate(slip))) {
            assertTrue(reader.getNumberOfPages() > 2);
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            int tablePages = 0;
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                String pageText = extractor.getTextFromPage(page);
                text.append(pageText);
                assertTrue(pageText.contains("Page " + page));
                if (pageText.contains("Basic pay")) {
                    assertTrue(pageText.contains("Earnings"));
                    assertTrue(pageText.contains("Deductions"));
                    tablePages++;
                }
            }
            assertTrue(tablePages >= 2);
            assertEquals(100, text.toString().split("Basic pay", -1).length - 1);
            assertTrue(text.toString().contains("Rupees Twenty seven thousand Only"));
            assertTrue(text.toString().contains("not confirmation of a bank transfer"));
        }
    }

    @Test
    void rejectsDraftAndUnsupportedGlyphsInsteadOfSilentlyDroppingText() {
        assertThrows(BusinessException.class, () -> service.generate(PayslipTestData.slip(
                "Demo", PayslipTestData.slip().earnings(), null)));
        assertThrows(BusinessException.class, () -> service.generate(PayslipTestData.slip(
                "Demo \uD83D\uDE00", PayslipTestData.slip().earnings(), LocalDateTime.now())));
    }

    @Test
    void fullComponentCatalogFitsOneA4PageWithoutOmittingZeroAmounts() throws Exception {
        var slip = PayslipTestData.fullSlip();
        try (PdfReader reader = new PdfReader(service.generate(slip))) {
            assertEquals(1, reader.getNumberOfPages(), "A standard full-catalog payslip should fit one page");
            assertEquals(595, Math.round(reader.getPageSize(1).getWidth()));
            assertEquals(842, Math.round(reader.getPageSize(1).getHeight()));
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            for (var component : SalaryComponentCode.values()) {
                assertTrue(text.contains(component.getLabel()), component.getLabel());
            }
            assertTrue(text.contains("NET PAYABLE"));
            assertTrue(text.contains("Page 1"));
            assertTrue(text.contains("No signature is required"));
            assertTrue(text.contains("0.00"));
        }
    }
}
