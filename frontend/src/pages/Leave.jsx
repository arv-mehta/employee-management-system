import { useCallback, useEffect, useState } from "react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";

const LEAVE_API = "/leaves";
const EMPLOYEE_API = "/employees";

function Leave() {
  const { user } = useAuth();
  const isEmployee = user?.role === "EMPLOYEE";

  const [leaves, setLeaves] = useState([]);
  const [employees, setEmployees] = useState([]);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [statusFilter, setStatusFilter] = useState("ALL");

  const [form, setForm] = useState({
    employeeId: "",
    leaveType: "CASUAL",
    startDate: "",
    endDate: "",
    reason: ""
  });

  const loadData = useCallback(async () => {
    try {
      setLoading(true);

      if (isEmployee) {
        const response = await api.get(`${LEAVE_API}/me`);

        setLeaves(response.data);
        setEmployees([]);
        return;
      }

      const [leaveResponse, employeeResponse] = await Promise.all([
        api.get(LEAVE_API),
        api.get(EMPLOYEE_API)
      ]);

      setLeaves(leaveResponse.data);
      setEmployees(employeeResponse.data);

    } catch (error) {
      console.error("Failed to load leave data", error);

      alert(
        error.response?.data?.message ||
        "Failed to load leave data"
      );
    } finally {
      setLoading(false);
    }
  }, [isEmployee]);

  useEffect(() => {
    let active = true;
    const request = isEmployee
      ? api.get(`${LEAVE_API}/me`).then((response) => ({
          leaves: response.data,
          employees: [],
        }))
      : Promise.all([api.get(LEAVE_API), api.get(EMPLOYEE_API)]).then(
          ([leaveResponse, employeeResponse]) => ({
            leaves: leaveResponse.data,
            employees: employeeResponse.data,
          })
        );

    request
      .then(({ leaves: loadedLeaves, employees: loadedEmployees }) => {
        if (active) {
          setLeaves(loadedLeaves);
          setEmployees(loadedEmployees);
        }
      })
      .catch((error) => {
        console.error("Failed to load leave data", error);
        if (active) {
          alert(
            error.response?.data?.message ||
            "Failed to load leave data"
          );
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [isEmployee]);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleApplyLeave = async (event) => {
    event.preventDefault();

    if (!form.startDate || !form.endDate) {
      alert("Please fill all required fields.");
      return;
    }

    if (!isEmployee && !form.employeeId) {
      alert("Please select an employee.");
      return;
    }

    if (form.startDate > form.endDate) {
      alert("Start date cannot be after end date.");
      return;
    }

    try {
      setSaving(true);

      const request = {
        leaveType: form.leaveType,
        startDate: form.startDate,
        endDate: form.endDate,
        reason: form.reason
      };

      if (!isEmployee) {
        request.employeeId = Number(form.employeeId);
      }

      await api.post(
        isEmployee
          ? `${LEAVE_API}/me`
          : LEAVE_API,
        request
      );

      setForm({
        employeeId: "",
        leaveType: "CASUAL",
        startDate: "",
        endDate: "",
        reason: ""
      });

      await loadData();

      alert("Leave request submitted successfully.");

    } catch (error) {
      console.error("Failed to apply leave", error);

      alert(
        error.response?.data?.message ||
        "Failed to submit leave request."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleApprove = async (leave) => {
    const confirmed = window.confirm(
      `Approve leave for ${leave.employeeName}?`
    );

    if (!confirmed) {
      return;
    }

    try {
      await api.patch(
        `${LEAVE_API}/${leave.id}/approve`
      );

      await loadData();

      alert("Leave approved successfully.");

    } catch (error) {
      console.error("Failed to approve leave", error);

      alert(
        error.response?.data?.message ||
        "Failed to approve leave."
      );
    }
  };

  const handleReject = async (leave) => {
    const confirmed = window.confirm(
      `Reject leave for ${leave.employeeName}?`
    );

    if (!confirmed) {
      return;
    }

    try {
      await api.patch(
        `${LEAVE_API}/${leave.id}/reject`
      );

      await loadData();

      alert("Leave rejected successfully.");

    } catch (error) {
      console.error("Failed to reject leave", error);

      alert(
        error.response?.data?.message ||
        "Failed to reject leave."
      );
    }
  };

  const filteredLeaves =
    statusFilter === "ALL"
      ? leaves
      : leaves.filter(
          leave => leave.status === statusFilter
        );

  const pendingCount = leaves.filter(
    leave => leave.status === "PENDING"
  ).length;

  const approvedCount = leaves.filter(
    leave => leave.status === "APPROVED"
  ).length;

  const rejectedCount = leaves.filter(
    leave => leave.status === "REJECTED"
  ).length;

  return (
    <div className="page-content">

      <div className="page-header">
        <div>
          <h1>
            {isEmployee ? "My Leave" : "Leave Management"}
          </h1>

          <p>
            {isEmployee
              ? "Apply for leave and view your leave history."
              : "Apply, review and manage employee leave requests."
            }
          </p>
        </div>
      </div>

      <div className="leave-stats">

        <div className="stat-card">
          <div className="stat-label">Total Requests</div>
          <div className="stat-value">{leaves.length}</div>
        </div>

        <div className="stat-card">
          <div className="stat-label">Pending</div>
          <div className="stat-value">{pendingCount}</div>
        </div>

        <div className="stat-card">
          <div className="stat-label">Approved</div>
          <div className="stat-value">{approvedCount}</div>
        </div>

        <div className="stat-card">
          <div className="stat-label">Rejected</div>
          <div className="stat-value">{rejectedCount}</div>
        </div>

      </div>

      <div className="leave-layout">

        {/* Apply Leave */}

        <div className="form-section">

          <h2>Apply Leave</h2>

          <form onSubmit={handleApplyLeave}>

            {!isEmployee && (
              <div className="form-group">

                <label>Employee *</label>

                <select
                  name="employeeId"
                  value={form.employeeId}
                  onChange={handleChange}
                  required
                >
                  <option value="">
                    Select employee
                  </option>

                  {employees
                    .filter(
                      employee =>
                        employee.employmentStatus === "ACTIVE"
                    )
                    .map(employee => (
                      <option
                        key={employee.id}
                        value={employee.id}
                      >
                        {employee.employeeCode} -{" "}
                        {employee.fullName}
                      </option>
                    ))}
                </select>

              </div>
            )}

            {isEmployee && (
              <div className="form-group">

                <label>Employee</label>

                <input
                  type="text"
                  value={
                    user?.fullName ||
                    user?.username ||
                    ""
                  }
                  disabled
                />

              </div>
            )}

            <div className="form-group">

              <label>Leave Type *</label>

              <select
                name="leaveType"
                value={form.leaveType}
                onChange={handleChange}
              >
                <option value="CASUAL">
                  Casual Leave
                </option>

                <option value="SICK">
                  Sick Leave
                </option>

                <option value="ANNUAL">
                  Annual Leave
                </option>

                <option value="EMERGENCY">
                  Emergency Leave
                </option>

                <option value="OTHER">
                  Other
                </option>

              </select>

            </div>

            <div className="leave-date-grid">

              <div className="form-group">

                <label>Start Date *</label>

                <input
                  type="date"
                  name="startDate"
                  value={form.startDate}
                  onChange={handleChange}
                  required
                />

              </div>

              <div className="form-group">

                <label>End Date *</label>

                <input
                  type="date"
                  name="endDate"
                  value={form.endDate}
                  onChange={handleChange}
                  required
                />

              </div>

            </div>

            <div className="form-group">

              <label>Reason</label>

              <textarea
                name="reason"
                value={form.reason}
                onChange={handleChange}
                placeholder="Enter reason for leave..."
              />

            </div>

            <button
              type="submit"
              className="primary-button"
              disabled={saving}
            >
              {saving
                ? "Submitting..."
                : "Submit Leave"}
            </button>

          </form>

        </div>

        {/* Leave List */}

        <div className="form-section">

          <div className="leave-list-header">

            <div>

              <h2>
                {isEmployee
                  ? "My Leave Requests"
                  : "Leave Requests"
                }
              </h2>

              <p className="employee-count">
                Showing {filteredLeaves.length} of{" "}
                {leaves.length}
              </p>

            </div>

            <div className="leave-list-controls">
              <button
                type="button"
                className="secondary-button refresh-button"
                disabled={loading}
                aria-label="Refresh leave requests"
                onClick={loadData}
              >
                <span aria-hidden="true">↻</span>
                Refresh
              </button>
              <select
                aria-label="Filter leave requests by status"
                value={statusFilter}
                onChange={(event) =>
                  setStatusFilter(event.target.value)
                }
              >
                <option value="ALL">All Status</option>
                <option value="PENDING">Pending</option>
                <option value="APPROVED">Approved</option>
                <option value="REJECTED">Rejected</option>
              </select>
            </div>

          </div>

          {loading ? (

            <div className="attendance-loading">
              Loading leave requests...
            </div>

          ) : filteredLeaves.length === 0 ? (

            <div className="empty-state">
              No leave requests found.
            </div>

          ) : (

            <div className="employee-table-container">

              <table className="employee-table">

                <thead>

                  <tr>

                    {!isEmployee && (
                      <th>Employee</th>
                    )}

                    <th>Leave Type</th>
                    <th>Start Date</th>
                    <th>End Date</th>
                    <th>Reason</th>
                    <th>Status</th>

                    {!isEmployee && (
                      <th>Action</th>
                    )}

                  </tr>

                </thead>

                <tbody>

                  {filteredLeaves.map(leave => (

                    <tr key={leave.id}>

                      {!isEmployee && (
                        <td>
                          <strong>
                            {leave.employeeName}
                          </strong>
                          <br />
                          <span className="table-secondary">
                            {leave.employeeCode}
                          </span>
                        </td>
                      )}

                      <td>{leave.leaveType}</td>

                      <td>{leave.startDate}</td>

                      <td>{leave.endDate}</td>

                      <td>
                        {leave.reason || "-"}
                      </td>

                      <td>

                        <span
                          className={`leave-status ${leave.status.toLowerCase()}`}
                        >
                          {leave.status}
                        </span>

                      </td>

                      {!isEmployee && (
                        <td>

                          {leave.status === "PENDING" && (

                            <div className="leave-actions">

                              <button
                                className="table-button"
                                onClick={() =>
                                  handleApprove(leave)
                                }
                              >
                                Approve
                              </button>

                              <button
                                className="table-button deactivate-button"
                                onClick={() =>
                                  handleReject(leave)
                                }
                              >
                                Reject
                              </button>

                            </div>

                          )}

                          {leave.status !== "PENDING" && (

                            <span className="table-secondary">

                              {leave.approvedByName
                                ? `Action by ${leave.approvedByName}`
                                : "-"}

                            </span>

                          )}

                        </td>
                      )}

                    </tr>

                  ))}

                </tbody>

              </table>

            </div>

          )}

        </div>

      </div>

    </div>
  );
}

export default Leave;