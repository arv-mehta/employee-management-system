import { useEffect, useState } from "react";
import axios from "axios";

const REPORT_API = "http://localhost:8080/api/reports";

function Reports() {
  const today = new Date().toISOString().split("T")[0];

  const firstDayOfMonth = new Date();
  firstDayOfMonth.setDate(1);
  const defaultStartDate = firstDayOfMonth
    .toISOString()
    .split("T")[0];

  const [reportType, setReportType] = useState("employees");

  const [startDate, setStartDate] = useState(defaultStartDate);
  const [endDate, setEndDate] = useState(today);

  const [data, setData] = useState([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadReport();
  }, [reportType]);

  const loadReport = async () => {
    try {
      setLoading(true);

      let response;

      if (reportType === "employees") {
        response = await axios.get(
          `${REPORT_API}/employees`
        );
      }

      if (reportType === "attendance") {
        response = await axios.get(
          `${REPORT_API}/attendance`,
          {
            params: {
              startDate,
              endDate
            }
          }
        );
      }

      if (reportType === "leaves") {
        response = await axios.get(
          `${REPORT_API}/leaves`,
          {
            params: {
              startDate,
              endDate
            }
          }
        );
      }

      setData(response.data);

    } catch (error) {
      console.error("Failed to load report", error);

      alert(
        error.response?.data?.message ||
        "Failed to load report"
      );
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateReport = () => {
    if (
      reportType !== "employees" &&
      startDate > endDate
    ) {
      alert("Start date cannot be after end date");
      return;
    }

    loadReport();
  };

  const downloadExcel = async () => {
    try {
      let url;

      if (reportType === "employees") {
        url = `${REPORT_API}/employees/export`;
      }

      if (reportType === "attendance") {
        url = `${REPORT_API}/attendance/export`;
      }

      if (reportType === "leaves") {
        url = `${REPORT_API}/leaves/export`;
      }

      const response = await axios.get(url, {
        params:
          reportType === "employees"
            ? {}
            : {
                startDate,
                endDate
              },
        responseType: "blob"
      });

      const blob = new Blob(
        [response.data],
        {
          type:
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        }
      );

      const downloadUrl =
        window.URL.createObjectURL(blob);

      const link =
        document.createElement("a");

      link.href = downloadUrl;

      link.download =
        reportType === "employees"
          ? "employee-report.xlsx"
          : reportType === "attendance"
          ? "attendance-report.xlsx"
          : "leave-report.xlsx";

      document.body.appendChild(link);

      link.click();

      link.remove();

      window.URL.revokeObjectURL(downloadUrl);

    } catch (error) {
      console.error(
        "Failed to download report",
        error
      );

      alert("Failed to download Excel report");
    }
  };

  const formatDate = (date) => {
    if (!date) {
      return "-";
    }

    return new Date(date).toLocaleDateString();
  };

  const renderEmployeeReport = () => (
    <div className="employee-table-container">
      <table className="employee-table">

        <thead>
          <tr>
            <th>Employee Code</th>
            <th>Name</th>
            <th>Mobile</th>
            <th>Designation</th>
            <th>Department</th>
            <th>Joining Date</th>
            <th>Status</th>
            <th>Work Location</th>
          </tr>
        </thead>

        <tbody>
          {data.map(employee => (
            <tr key={employee.id}>

              <td>
                <strong>
                  {employee.employeeCode}
                </strong>
              </td>

              <td>{employee.fullName}</td>

              <td>{employee.mobileNumber}</td>

              <td>{employee.designation}</td>

              <td>{employee.department}</td>

              <td>
                {formatDate(employee.dateOfJoining)}
              </td>

              <td>
                <span
                  className={`leave-status ${
                    employee.employmentStatus?.toLowerCase()
                  }`}
                >
                  {employee.employmentStatus}
                </span>
              </td>

              <td>{employee.workLocation}</td>

            </tr>
          ))}
        </tbody>

      </table>
    </div>
  );

  const renderAttendanceReport = () => (
    <div className="employee-table-container">
      <table className="employee-table">

        <thead>
          <tr>
            <th>Date</th>
            <th>Employee Code</th>
            <th>Name</th>
            <th>Department</th>
            <th>Designation</th>
            <th>Check In</th>
            <th>Check Out</th>
            <th>Status</th>
          </tr>
        </thead>

        <tbody>
          {data.map((record, index) => (
            <tr
              key={`${record.employeeId}-${record.attendanceDate}-${index}`}
            >

              <td>
                {formatDate(
                  record.attendanceDate
                )}
              </td>

              <td>
                <strong>
                  {record.employeeCode}
                </strong>
              </td>

              <td>{record.employeeName}</td>

              <td>{record.department}</td>

              <td>{record.designation}</td>

              <td>
                {record.checkIn
                  ? record.checkIn.substring(0, 5)
                  : "-"}
              </td>

              <td>
                {record.checkOut
                  ? record.checkOut.substring(0, 5)
                  : "-"}
              </td>

              <td>
                <span
                  className={`leave-status ${
                    record.status?.toLowerCase()
                  }`}
                >
                  {record.status}
                </span>
              </td>

            </tr>
          ))}
        </tbody>

      </table>
    </div>
  );

  const renderLeaveReport = () => (
    <div className="employee-table-container">
      <table className="employee-table">

        <thead>
          <tr>
            <th>Employee</th>
            <th>Department</th>
            <th>Leave Type</th>
            <th>Start Date</th>
            <th>End Date</th>
            <th>Reason</th>
            <th>Status</th>
            <th>Action By</th>
          </tr>
        </thead>

        <tbody>
          {data.map(leave => (
            <tr key={leave.id}>

              <td>
                <strong>
                  {leave.employeeCode}
                </strong>
                <br />
                <span className="table-secondary">
                  {leave.employeeName}
                </span>
              </td>

              <td>{leave.department}</td>

              <td>{leave.leaveType}</td>

              <td>
                {formatDate(leave.startDate)}
              </td>

              <td>
                {formatDate(leave.endDate)}
              </td>

              <td>
                {leave.reason || "-"}
              </td>

              <td>
                <span
                  className={`leave-status ${
                    leave.status?.toLowerCase()
                  }`}
                >
                  {leave.status}
                </span>
              </td>

              <td>
                {leave.approvedByName || "-"}
              </td>

            </tr>
          ))}
        </tbody>

      </table>
    </div>
  );

  return (
    <div className="page-container">

      <div className="page-header">

        <div>
          <h1>Reports</h1>

          <p>
            View and export employee, attendance and
            leave reports
          </p>
        </div>

      </div>

      {/* Report Controls */}

      <div className="form-section">

        <h2>Report Filters</h2>

        <div className="report-filters">

          <div className="form-group">

            <label>Report Type</label>

            <select
              value={reportType}
              onChange={(event) =>
                setReportType(event.target.value)
              }
            >
              <option value="employees">
                Employee Report
              </option>

              <option value="attendance">
                Attendance Report
              </option>

              <option value="leaves">
                Leave Report
              </option>
            </select>

          </div>

          {reportType !== "employees" && (
            <>
              <div className="form-group">

                <label>Start Date</label>

                <input
                  type="date"
                  value={startDate}
                  onChange={(event) =>
                    setStartDate(event.target.value)
                  }
                />

              </div>

              <div className="form-group">

                <label>End Date</label>

                <input
                  type="date"
                  value={endDate}
                  onChange={(event) =>
                    setEndDate(event.target.value)
                  }
                />

              </div>
            </>
          )}

          <div className="report-actions">

            <button
              className="primary-button"
              onClick={handleGenerateReport}
              disabled={loading}
            >
              {loading
                ? "Loading..."
                : "Generate Report"}
            </button>

            <button
              className="table-button"
              onClick={downloadExcel}
              disabled={loading}
            >
              Export Excel
            </button>

          </div>

        </div>

      </div>

      {/* Report Result */}

      <div className="details-card">

        <div className="leave-list-header">

          <div>
            <h2>
              {reportType === "employees"
                ? "Employee Report"
                : reportType === "attendance"
                ? "Attendance Report"
                : "Leave Report"}
            </h2>

            <p className="table-secondary">
              {data.length} record
              {data.length !== 1 ? "s" : ""}
            </p>
          </div>

        </div>

        {loading ? (
          <p>Loading report...</p>
        ) : data.length === 0 ? (
          <div className="empty-state">
            No records found for the selected filters.
          </div>
        ) : (
          <>
            {reportType === "employees" &&
              renderEmployeeReport()}

            {reportType === "attendance" &&
              renderAttendanceReport()}

            {reportType === "leaves" &&
              renderLeaveReport()}
          </>
        )}

      </div>

    </div>
  );
}

export default Reports;