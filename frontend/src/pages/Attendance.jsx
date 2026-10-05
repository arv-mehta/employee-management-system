import { useEffect, useState } from "react";
import axios from "axios";

const API_URL = "http://localhost:8080";

function Attendance() {
  const [employees, setEmployees] = useState([]);
  const [attendance, setAttendance] = useState({});
  const [selectedDate, setSelectedDate] = useState(
    new Date().toISOString().split("T")[0]
  );
  const [loading, setLoading] = useState(true);
  const [savingEmployee, setSavingEmployee] = useState(null);

  useEffect(() => {
    loadAttendance();
  }, [selectedDate]);

  const loadAttendance = async () => {
    setLoading(true);

    try {
      const [employeeResponse, attendanceResponse] = await Promise.all([
        axios.get(`${API_URL}/api/employees`),
        axios.get(`${API_URL}/api/attendance`, {
          params: { date: selectedDate }
        })
      ]);

      setEmployees(employeeResponse.data);

      const attendanceMap = {};

      attendanceResponse.data.forEach(record => {
        attendanceMap[record.employeeId] = record;
      });

      setAttendance(attendanceMap);
    } catch (error) {
      console.error("Failed to load attendance", error);
    } finally {
      setLoading(false);
    }
  };

    const handleStatusChange = (employee, status) => {
    const existingRecord = attendance[employee.id];

    let checkIn = existingRecord?.checkIn || null;
    let checkOut = existingRecord?.checkOut || null;

    if (status === "PRESENT") {
        checkIn = checkIn || "09:00:00";
        checkOut = checkOut || "18:00:00";
    }

    if (status === "HALF_DAY") {
        checkIn = checkIn || "09:00:00";
        checkOut = checkOut || "13:00:00";
    }

    if (["ABSENT", "LEAVE", "HOLIDAY"].includes(status)) {
        checkIn = null;
        checkOut = null;
    }

    setAttendance(prev => ({
        ...prev,
        [employee.id]: {
        ...existingRecord,
        employeeId: employee.id,
        attendanceDate: selectedDate,
        checkIn,
        checkOut,
        status
        }
    }));
    };

    const saveAttendance = async (employee) => {
    const record = attendance[employee.id];

    if (!record || !record.status || record.status === "NOT_MARKED") {
        return;
    }

    setSavingEmployee(employee.id);

    const payload = {
        employeeId: employee.id,
        attendanceDate: selectedDate,
        checkIn: record.checkIn || null,
        checkOut: record.checkOut || null,
        status: record.status
    };

    try {
        let response;

        if (record.id) {
        response = await axios.put(
            `${API_URL}/api/attendance/${record.id}`,
            payload
        );
        } else {
        response = await axios.post(
            `${API_URL}/api/attendance`,
            payload
        );
        }

        setAttendance(prev => ({
        ...prev,
        [employee.id]: response.data
        }));

    } catch (error) {
        console.error("Failed to save attendance", error);

        alert(
        error.response?.data?.message ||
        "Failed to save attendance"
        );
    } finally {
        setSavingEmployee(null);
    }
    };

  const getStatusClass = (status) => {
    if (status === "PRESENT") return "status active";
    if (status === "ABSENT") return "status inactive";
    return "status";
  };

    const attendanceRecords = Object.values(attendance);

    const presentCount = attendanceRecords.filter(
    record => record.status === "PRESENT"
    ).length;

    const absentCount = attendanceRecords.filter(
    record => record.status === "ABSENT"
    ).length;

    const halfDayCount = attendanceRecords.filter(
    record => record.status === "HALF_DAY"
    ).length;

    const leaveCount = attendanceRecords.filter(
    record => record.status === "LEAVE"
    ).length;
  return (
    <main className="dashboard">

      <div className="page-header">
        <div>
          <h1>Attendance</h1>
          <p>Manage daily employee attendance</p>
        </div>

        <div className="attendance-date">
          <label>Date</label>

          <input
            type="date"
            value={selectedDate}
            onChange={(event) => setSelectedDate(event.target.value)}
          />
        </div>
      </div>

    <div className="stats attendance-stats">

    <div className="card">
        <h3>Total Employees</h3>
        <p>{employees.length}</p>
    </div>

    <div className="card">
        <h3>Present</h3>
        <p>{presentCount}</p>
    </div>

    <div className="card">
        <h3>Absent</h3>
        <p>{absentCount}</p>
    </div>

    <div className="card">
        <h3>Half Day</h3>
        <p>{halfDayCount}</p>
    </div>

    <div className="card">
        <h3>Leave</h3>
        <p>{leaveCount}</p>
    </div>

    </div>
      <div className="employee-table-container">

        {loading ? (
          <div className="attendance-loading">
            Loading attendance...
          </div>
        ) : (

          <table className="employee-table">

            <thead>
              <tr>
                <th>Employee Code</th>
                <th>Name</th>
                <th>Designation</th>
                <th>Department</th>
                <th>Check In</th>
                <th>Check Out</th>
                <th>Status</th>
                <th>Mark</th>
              </tr>
            </thead>

            <tbody>

              {employees.map(employee => {

                const record = attendance[employee.id];

                const status = record?.status || "NOT_MARKED";

                return (
                  <tr key={employee.id}>

                    <td>{employee.employeeCode}</td>

                    <td>{employee.fullName}</td>

                    <td>{employee.designation}</td>

                    <td>{employee.department}</td>

                    <td>
                    <input
                        type="time"
                        value={record?.checkIn?.substring(0, 5) || ""}
                        disabled={
                        savingEmployee === employee.id ||
                        !["PRESENT", "HALF_DAY"].includes(status)
                        }
                        onChange={(event) => {
                        setAttendance(prev => ({
                            ...prev,
                            [employee.id]: {
                            ...prev[employee.id],
                            checkIn: event.target.value
                            }
                        }));
                        }}
                    />
                    </td>
                    <td>
                    <input
                        type="time"
                        value={record?.checkOut?.substring(0, 5) || ""}
                        disabled={
                        savingEmployee === employee.id ||
                        !["PRESENT", "HALF_DAY"].includes(status)
                        }
                        onChange={(event) => {
                        setAttendance(prev => ({
                            ...prev,
                            [employee.id]: {
                            ...prev[employee.id],
                            checkOut: event.target.value
                            }
                        }));
                        }}
                    />
                    </td>
                    <td>
                        <div className="attendance-action">
                            <select
                            value={status}
                            disabled={savingEmployee === employee.id}
                            onChange={(event) =>
                                handleStatusChange(
                                employee,
                                event.target.value
                                )
                            }
                            >
                            <option value="NOT_MARKED">Select</option>
                            <option value="PRESENT">Present</option>
                            <option value="ABSENT">Absent</option>
                            <option value="HALF_DAY">Half Day</option>
                            <option value="LEAVE">Leave</option>
                            <option value="HOLIDAY">Holiday</option>
                            </select>

                            <button
                            className="table-button"
                            disabled={
                                savingEmployee === employee.id ||
                                !record ||
                                record.status === "NOT_MARKED"
                            }
                            onClick={() => saveAttendance(employee)}
                            >
                            {savingEmployee === employee.id ? "Saving..." : "Save"}
                            </button>
                        </div>
                    </td>
                  </tr>
                );
              })}

            </tbody>

          </table>

        )}

      </div>

    </main>
  );
}

export default Attendance;