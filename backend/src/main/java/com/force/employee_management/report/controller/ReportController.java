package com.force.employee_management.report.controller;

import com.force.employee_management.report.dto.AttendanceReportResponse;
import com.force.employee_management.report.dto.EmployeeReportResponse;
import com.force.employee_management.report.dto.LeaveReportResponse;
import com.force.employee_management.report.service.ExcelExportService;
import com.force.employee_management.report.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final MediaType EXCEL_MEDIA_TYPE =
            MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );

    private final ReportService reportService;
    private final ExcelExportService excelExportService;

    public ReportController(
            ReportService reportService,
            ExcelExportService excelExportService
    ) {
        this.reportService = reportService;
        this.excelExportService = excelExportService;
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/employees")
    public ResponseEntity<List<EmployeeReportResponse>>
    getEmployeeReport() {

        return ResponseEntity.ok(
                reportService.getEmployeeReport()
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/attendance")
    public ResponseEntity<List<AttendanceReportResponse>>
    getAttendanceReport(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {

        return ResponseEntity.ok(
                reportService.getAttendanceReport(
                        startDate,
                        endDate
                )
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/leaves")
    public ResponseEntity<List<LeaveReportResponse>>
    getLeaveReport(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {

        return ResponseEntity.ok(
                reportService.getLeaveReport(
                        startDate,
                        endDate
                )
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/employees/export")
    public ResponseEntity<byte[]> exportEmployees() throws IOException {

        byte[] file =
                excelExportService.exportEmployees(
                        reportService.getEmployeeReport()
                );

        return buildExcelResponse(
                file,
                "employee-report.xlsx"
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/attendance/export")
    public ResponseEntity<byte[]> exportAttendance(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) throws IOException {

        byte[] file =
                excelExportService.exportAttendance(
                        reportService.getAttendanceReport(
                                startDate,
                                endDate
                        )
                );

        return buildExcelResponse(
                file,
                "attendance-report.xlsx"
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/leaves/export")
    public ResponseEntity<byte[]> exportLeaves(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) throws IOException {

        byte[] file =
                excelExportService.exportLeaves(
                        reportService.getLeaveReport(
                                startDate,
                                endDate
                        )
                );

        return buildExcelResponse(
                file,
                "leave-report.xlsx"
        );
    }

    private ResponseEntity<byte[]> buildExcelResponse(
            byte[] file,
            String fileName
    ) {

        return ResponseEntity.ok()
                .contentType(EXCEL_MEDIA_TYPE)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition
                                .attachment()
                                .filename(fileName)
                                .build()
                                .toString()
                )
                .body(file);
    }
}