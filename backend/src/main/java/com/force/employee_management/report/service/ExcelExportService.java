package com.force.employee_management.report.service;

import com.force.employee_management.report.dto.AttendanceReportResponse;
import com.force.employee_management.report.dto.EmployeeReportResponse;
import com.force.employee_management.report.dto.LeaveReportResponse;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class ExcelExportService {

    public byte[] exportEmployees(
            List<EmployeeReportResponse> employees
    ) throws IOException {

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet = workbook.createSheet("Employees");

            Row header = sheet.createRow(0);

            String[] columns = {
                    "Employee Code",
                    "Name",
                    "Mobile",
                    "Email",
                    "Designation",
                    "Department",
                    "Skill Set",
                    "Joining Date",
                    "Status",
                    "Reporting Manager",
                    "Work Location"
            };

            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
            }

            int rowIndex = 1;

            for (EmployeeReportResponse employee : employees) {

                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(employee.getEmployeeCode());
                row.createCell(1).setCellValue(employee.getFullName());
                row.createCell(2).setCellValue(employee.getMobileNumber());
                row.createCell(3).setCellValue(
                        employee.getEmail() == null
                                ? ""
                                : employee.getEmail()
                );
                row.createCell(4).setCellValue(employee.getDesignation());
                row.createCell(5).setCellValue(employee.getDepartment());
                row.createCell(6).setCellValue(employee.getSkillSet());
                row.createCell(7).setCellValue(
                        employee.getDateOfJoining() == null
                                ? ""
                                : employee.getDateOfJoining().toString()
                );
                row.createCell(8).setCellValue(employee.getEmploymentStatus().toString());
                row.createCell(9).setCellValue(employee.getReportingManager());
                row.createCell(10).setCellValue(employee.getWorkLocation());
            }

            autoSizeColumns(sheet, columns.length);

            return writeWorkbook(workbook);
        }
    }

    public byte[] exportAttendance(
            List<AttendanceReportResponse> attendance
    ) throws IOException {

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet = workbook.createSheet("Attendance");

            Row header = sheet.createRow(0);

            String[] columns = {
                    "Employee Code",
                    "Employee Name",
                    "Department",
                    "Designation",
                    "Date",
                    "Check In",
                    "Check Out",
                    "Status"
            };

            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
            }

            int rowIndex = 1;

            for (AttendanceReportResponse record : attendance) {

                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(record.getEmployeeCode());
                row.createCell(1).setCellValue(record.getEmployeeName());
                row.createCell(2).setCellValue(record.getDepartment());
                row.createCell(3).setCellValue(record.getDesignation());
                row.createCell(4).setCellValue(
                        record.getAttendanceDate().toString()
                );
                row.createCell(5).setCellValue(
                        record.getCheckIn() == null
                                ? ""
                                : record.getCheckIn().toString()
                );
                row.createCell(6).setCellValue(
                        record.getCheckOut() == null
                                ? ""
                                : record.getCheckOut().toString()
                );
                row.createCell(7).setCellValue(record.getStatus().toString());
            }

            autoSizeColumns(sheet, columns.length);

            return writeWorkbook(workbook);
        }
    }

    public byte[] exportLeaves(
            List<LeaveReportResponse> leaves
    ) throws IOException {

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet = workbook.createSheet("Leaves");

            Row header = sheet.createRow(0);

            String[] columns = {
                    "Employee Code",
                    "Employee Name",
                    "Department",
                    "Leave Type",
                    "Start Date",
                    "End Date",
                    "Reason",
                    "Status",
                    "Approved/Rejected By"
            };

            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
            }

            int rowIndex = 1;

            for (LeaveReportResponse leave : leaves) {

                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(leave.getEmployeeCode());
                row.createCell(1).setCellValue(leave.getEmployeeName());
                row.createCell(2).setCellValue(leave.getDepartment());
                row.createCell(3).setCellValue(leave.getLeaveType());
                row.createCell(4).setCellValue(
                        leave.getStartDate().toString()
                );
                row.createCell(5).setCellValue(
                        leave.getEndDate().toString()
                );
                row.createCell(6).setCellValue(
                        leave.getReason() == null
                                ? ""
                                : leave.getReason()
                );
                row.createCell(7).setCellValue(leave.getStatus().toString());
                row.createCell(8).setCellValue(
                        leave.getApprovedByName() == null
                                ? ""
                                : leave.getApprovedByName()
                );
            }

            autoSizeColumns(sheet, columns.length);

            return writeWorkbook(workbook);
        }
    }

    private void autoSizeColumns(
            Sheet sheet,
            int numberOfColumns
    ) {

        for (int i = 0; i < numberOfColumns; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private byte[] writeWorkbook(
            Workbook workbook
    ) {

        try (ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException ex) {
            throw new RuntimeException(
                    "Failed to generate Excel file",
                    ex
            );
        }
    }
}
