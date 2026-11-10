import { useEffect, useState } from "react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";

function Attendance() {
  const { user } = useAuth();

  return user?.role === "EMPLOYEE"
    ? <EmployeeAttendance user={user} />
    : <AdminAttendance />;
}

function AdminAttendance() {
  const [employees, setEmployees] = useState([]);
  const [attendance, setAttendance] = useState({});
  const [selectedDate, setSelectedDate] = useState(getLocalDate());
  const [loading, setLoading] = useState(true);
  const [savingEmployee, setSavingEmployee] = useState(null);
  const [error, setError] = useState("");
  const [refreshCount, setRefreshCount] = useState(0);
  const [statusFilter, setStatusFilter] = useState("ALL");

  useEffect(() => {
    let active = true;

    Promise.all([
      api.get("/employees"),
      api.get("/attendance", { params: { date: selectedDate } }),
    ])
      .then(([employeeResponse, attendanceResponse]) => {
        if (!active) {
          return;
        }

        setEmployees(
          employeeResponse.data.filter(
            (employee) => employee.employmentStatus === "ACTIVE"
          )
        );
        setAttendance(
          Object.fromEntries(
            attendanceResponse.data.map((record) => [record.employeeId, record])
          )
        );
      })
      .catch((loadError) => {
        console.error("Failed to load attendance", loadError);
        if (active) {
          setError(
            loadError.response?.data?.message || "Failed to load attendance."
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
  }, [selectedDate, refreshCount]);

  const handleStatusChange = (employee, status) => {
    const existingRecord = attendance[employee.id];
    let checkIn = existingRecord?.checkIn || null;
    let checkOut = existingRecord?.checkOut || null;

    if (status === "PRESENT") {
      checkIn = checkIn || "09:00:00";
      checkOut = checkOut || "18:00:00";
    } else if (status === "HALF_DAY") {
      checkIn = checkIn || "09:00:00";
      checkOut = checkOut || "13:00:00";
    } else if (["ABSENT", "LEAVE", "HOLIDAY"].includes(status)) {
      checkIn = null;
      checkOut = null;
    }

    setAttendance((previous) => ({
      ...previous,
      [employee.id]: {
        ...existingRecord,
        employeeId: employee.id,
        attendanceDate: selectedDate,
        checkIn,
        checkOut,
        status,
      },
    }));
  };

  const handleTimeChange = (employeeId, field, value) => {
    setAttendance((previous) => ({
      ...previous,
      [employeeId]: {
        ...previous[employeeId],
        [field]: value || null,
      },
    }));
  };

  const saveAttendance = async (employee) => {
    const record = attendance[employee.id];

    if (!record?.status || record.status === "NOT_MARKED") {
      return;
    }

    setSavingEmployee(employee.id);
    setError("");

    const payload = {
      employeeId: employee.id,
      attendanceDate: selectedDate,
      checkIn: record.checkIn || null,
      checkOut: record.checkOut || null,
      status: record.status,
    };

    try {
      const response = record.id
        ? await api.put(`/attendance/${record.id}`, payload)
        : await api.post("/attendance", payload);

      setAttendance((previous) => ({
        ...previous,
        [employee.id]: response.data,
      }));
    } catch (saveError) {
      console.error("Failed to save attendance", saveError);
      setError(
        saveError.response?.data?.message || "Failed to save attendance."
      );
    } finally {
      setSavingEmployee(null);
    }
  };

  const records = Object.values(attendance);
  const filteredEmployees = employees.filter((employee) => {
    const status = attendance[employee.id]?.status || "NOT_MARKED";
    return statusFilter === "ALL" || status === statusFilter;
  });
  const counts = {
    present: records.filter((record) => record.status === "PRESENT").length,
    absent: records.filter((record) => record.status === "ABSENT").length,
    halfDay: records.filter((record) => record.status === "HALF_DAY").length,
    leave: records.filter((record) => record.status === "LEAVE").length,
  };

  return (
    <main className="dashboard">
      <div className="page-header">
        <div>
          <h1>Attendance</h1>
          <p>Review and record daily workforce attendance.</p>
        </div>
        <div className="attendance-controls">
          <label className="attendance-date">
            <span>Date</span>
            <input
              type="date"
              value={selectedDate}
              onChange={(event) => {
                setLoading(true);
                setError("");
                setSelectedDate(event.target.value);
              }}
            />
          </label>
          <button
            type="button"
            className="secondary-button refresh-button"
            disabled={loading}
            onClick={() => {
              setLoading(true);
              setError("");
              setRefreshCount((count) => count + 1);
            }}
          >
            <span aria-hidden="true">↻</span>
            Refresh
          </button>
        </div>
      </div>

      <div className="stats attendance-stats">
        <AttendanceStat label="Active employees" value={employees.length} />
        <AttendanceStat label="Present" value={counts.present} />
        <AttendanceStat label="Absent" value={counts.absent} />
        <AttendanceStat label="Half day" value={counts.halfDay} />
        <AttendanceStat label="On leave" value={counts.leave} />
      </div>

      {error && <div className="error-message" role="alert">{error}</div>}

      <div className="attendance-filter">
        <label htmlFor="attendance-status-filter">Filter by status</label>
        <select
          id="attendance-status-filter"
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
        >
          <option value="ALL">All statuses</option>
          <option value="NOT_MARKED">Not marked</option>
          <option value="PRESENT">Present</option>
          <option value="ABSENT">Absent</option>
          <option value="HALF_DAY">Half day</option>
          <option value="LEAVE">Leave</option>
          <option value="HOLIDAY">Holiday</option>
        </select>
      </div>

      <div className="employee-table-container">
        {loading ? (
          <div className="attendance-loading">Loading attendance...</div>
        ) : (
          <table className="employee-table attendance-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Designation</th>
                <th>Department</th>
                <th>Check in</th>
                <th>Check out</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {filteredEmployees.length === 0 ? (
                <tr>
                  <td colSpan="7" className="empty-state">
                    {employees.length === 0
                      ? "No active employees found."
                      : "No employees match this status."}
                  </td>
                </tr>
              ) : (
                filteredEmployees.map((employee) => {
                  const record = attendance[employee.id];
                  const status = record?.status || "NOT_MARKED";
                  const isSaving = savingEmployee === employee.id;

                  return (
                    <tr key={employee.id}>
                      <td>
                        <strong>{employee.fullName}</strong>
                        <br />
                        <span className="table-secondary">
                          {employee.employeeCode}
                        </span>
                      </td>
                      <td>{employee.designation}</td>
                      <td>{employee.department}</td>
                      <td>
                        <input
                          type="time"
                          aria-label={`Check in for ${employee.fullName}`}
                          value={record?.checkIn?.substring(0, 5) || ""}
                          disabled={isSaving || !["PRESENT", "HALF_DAY"].includes(status)}
                          onChange={(event) =>
                            handleTimeChange(employee.id, "checkIn", event.target.value)
                          }
                        />
                      </td>
                      <td>
                        <input
                          type="time"
                          aria-label={`Check out for ${employee.fullName}`}
                          value={record?.checkOut?.substring(0, 5) || ""}
                          disabled={isSaving || !["PRESENT", "HALF_DAY"].includes(status)}
                          onChange={(event) =>
                            handleTimeChange(employee.id, "checkOut", event.target.value)
                          }
                        />
                      </td>
                      <td>
                        <select
                          aria-label={`Attendance status for ${employee.fullName}`}
                          value={status}
                          disabled={isSaving}
                          onChange={(event) =>
                            handleStatusChange(employee, event.target.value)
                          }
                        >
                          <option value="NOT_MARKED">Not marked</option>
                          <option value="PRESENT">Present</option>
                          <option value="ABSENT">Absent</option>
                          <option value="HALF_DAY">Half day</option>
                          <option value="LEAVE">Leave</option>
                          <option value="HOLIDAY">Holiday</option>
                        </select>
                      </td>
                      <td>
                        <button
                          className="table-button"
                          disabled={isSaving || !record?.status || status === "NOT_MARKED"}
                          onClick={() => saveAttendance(employee)}
                        >
                          {isSaving ? "Saving..." : "Save"}
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        )}
      </div>
    </main>
  );
}

function EmployeeAttendance({ user }) {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const today = getLocalDate();
  const todayRecord = history.find((record) => record.attendanceDate === today);

  useEffect(() => {
    let isMounted = true;

    async function loadHistory() {
      setLoading(true);
      setError("");

      try {
        const response = await api.get("/attendance/me");
        if (isMounted) {
          setHistory(response.data);
        }
      } catch (loadError) {
        console.error("Failed to load personal attendance", loadError);
        if (isMounted) {
          setError(
            loadError.response?.data?.message ||
            "Unable to load your attendance. Please contact your administrator if your employee profile is not linked."
          );
        }
      } finally {
        if (isMounted) {
          setLoading(false);
        }
      }
    }

    loadHistory();
    return () => {
      isMounted = false;
    };
  }, []);

  const handlePunch = async (action) => {
    setSaving(true);
    setError("");

    try {
      const response = await api.post(`/attendance/me/${action}`);
      setHistory((previous) => [
        response.data,
        ...previous.filter(
          (record) => record.attendanceDate !== response.data.attendanceDate
        ),
      ]);
    } catch (punchError) {
      console.error(`Failed to ${action.replace("-", " ")} attendance`, punchError);
      setError(
        punchError.response?.data?.message ||
        "Unable to update your attendance. Please try again."
      );
    } finally {
      setSaving(false);
    }
  };

  const canCheckIn = !todayRecord?.checkIn && todayRecord?.status !== "ABSENT"
    && todayRecord?.status !== "LEAVE" && todayRecord?.status !== "HOLIDAY";
  const canCheckOut = Boolean(todayRecord?.checkIn && !todayRecord?.checkOut);

  return (
    <main className="dashboard">
      <div className="page-header">
        <div>
          <h1>My Attendance</h1>
          <p>Track today’s work hours and review your recent attendance.</p>
        </div>
        <span className="attendance-today">{formatDate(today)}</span>
      </div>

      {error && <div className="error-message" role="alert">{error}</div>}

      <section className="self-attendance-card">
        <div className="self-attendance-intro">
          <span className="self-attendance-eyebrow">TODAY’S SHIFT</span>
          <h2>{user?.fullName || user?.username || "Your attendance"}</h2>
          <p>{todayRecord?.status || "Not checked in yet"}</p>
        </div>
        <div className="self-attendance-times">
          <div>
            <span>Check in</span>
            <strong>{formatTime(todayRecord?.checkIn)}</strong>
          </div>
          <div>
            <span>Check out</span>
            <strong>{formatTime(todayRecord?.checkOut)}</strong>
          </div>
        </div>
        <div className="self-attendance-actions">
          <button
            className="primary-button"
            disabled={loading || saving || !canCheckIn}
            onClick={() => handlePunch("check-in")}
          >
            {saving && canCheckIn ? "Updating..." : "Check in"}
          </button>
          <button
            className="secondary-button"
            disabled={loading || saving || !canCheckOut}
            onClick={() => handlePunch("check-out")}
          >
            {saving && canCheckOut ? "Updating..." : "Check out"}
          </button>
        </div>
      </section>

      <section className="details-card attendance-history">
        <div className="leave-list-header">
          <div>
            <h2>Attendance history</h2>
            <p className="table-secondary">Your recent recorded work days</p>
          </div>
          <span className="attendance-history-count">
            {history.length} {history.length === 1 ? "record" : "records"}
          </span>
        </div>

        {loading ? (
          <div className="attendance-loading">Loading your attendance...</div>
        ) : history.length === 0 ? (
          <div className="empty-state">
            No attendance records yet. Check in to start today’s record.
          </div>
        ) : (
          <div className="employee-table-container">
            <table className="employee-table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Check in</th>
                  <th>Check out</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {history.slice(0, 10).map((record) => (
                  <tr key={record.id}>
                    <td>{formatDate(record.attendanceDate)}</td>
                    <td>{formatTime(record.checkIn)}</td>
                    <td>{formatTime(record.checkOut)}</td>
                    <td>
                      <span className={`status ${record.status === "PRESENT" ? "active" : ""}`}>
                        {record.status.replaceAll("_", " ")}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </main>
  );
}

function AttendanceStat({ label, value }) {
  return (
    <div className="card">
      <h3>{label}</h3>
      <p>{value}</p>
    </div>
  );
}

function getLocalDate() {
  const now = new Date();
  const offset = now.getTimezoneOffset() * 60_000;
  return new Date(now.getTime() - offset).toISOString().slice(0, 10);
}

function formatDate(value) {
  return new Date(`${value}T00:00:00`).toLocaleDateString(undefined, {
    year: "numeric",
    month: "short",
    day: "numeric",
  });
}

function formatTime(value) {
  return value ? value.substring(0, 5) : "—";
}

export default Attendance;
