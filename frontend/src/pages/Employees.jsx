import { useEffect, useState } from "react";
import api from "../services/api";
import { useNavigate } from "react-router-dom";
import { getEmployees } from "../services/employeeService";

function Employees() {
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);

  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [departmentFilter, setDepartmentFilter] = useState("ALL");

  const navigate = useNavigate();
  const openEmployee = (employeeId) => navigate(`/employees/${employeeId}`);

  useEffect(() => {
    loadEmployees();
  }, []);

  const loadEmployees = async () => {
    try {
      const data = await getEmployees();
      setEmployees(data);
    } catch (error) {
      console.error("Failed to load employees", error);
    } finally {
      setLoading(false);
    }
  };

  const departments = [
    ...new Set(
      employees
        .map(employee => employee.department)
        .filter(Boolean)
    )
  ];

  const filteredEmployees = employees.filter(employee => {
    const search = searchTerm.toLowerCase();

    const matchesSearch =
      employee.employeeCode?.toLowerCase().includes(search) ||
      employee.fullName?.toLowerCase().includes(search) ||
      employee.mobileNumber?.toLowerCase().includes(search) ||
      employee.designation?.toLowerCase().includes(search);

    const matchesStatus =
      statusFilter === "ALL" ||
      employee.employmentStatus === statusFilter;

    const matchesDepartment =
      departmentFilter === "ALL" ||
      employee.department === departmentFilter;

    return matchesSearch && matchesStatus && matchesDepartment;
  });

  const handleDeactivate = async (employee) => {
    const confirmed = window.confirm(
    `Are you sure you want to deactivate ${employee.fullName} (${employee.employeeCode})?`
    );

    if (!confirmed) return;

    try {
    await api.patch(
        `/employees/${employee.id}/deactivate`
    );

    await loadEmployees();

    alert(`${employee.fullName} has been deactivated.`);
    } catch (error) {
    console.error("Failed to deactivate employee", error);

    alert(
        error.response?.data?.message ||
        "Failed to deactivate employee. Please try again."
    );
    }
  };
  if (loading) {
    return <main className="dashboard">Loading employees...</main>;
  }

  return (
    <main className="dashboard">

      <div className="page-header">
        <div>
          <h1>Employees</h1>
          <p>Manage construction workforce</p>
        </div>

        <button
          className="primary-button"
          onClick={() => navigate("/employees/add")}
        >
          + Add Employee
        </button>
      </div>

      {/* Filters */}
      <div className="employee-filters">

        <input
          type="text"
          placeholder="Search by code, name, mobile or designation..."
          value={searchTerm}
          onChange={(event) => setSearchTerm(event.target.value)}
        />

        <select
          value={departmentFilter}
          onChange={(event) => setDepartmentFilter(event.target.value)}
        >
          <option value="ALL">All Departments</option>

          {departments.map(department => (
            <option key={department} value={department}>
              {department}
            </option>
          ))}
        </select>

        <select
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
        >
          <option value="ALL">All Status</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>

      </div>

      <div className="employee-table-container">

        <table className="employee-table">

          <thead>
            <tr>
              <th>Employee Code</th>
              <th>Name</th>
              <th>Designation</th>
              <th>Department</th>
              <th>Location</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>

          <tbody>

            {filteredEmployees.length === 0 ? (

              <tr>
                <td colSpan="7" className="empty-state">
                  No employees found
                </td>
              </tr>

            ) : (

              filteredEmployees.map(employee => (

                <tr
                  key={employee.id}
                  className="employee-row-clickable"
                  tabIndex={0}
                  aria-label={`View ${employee.fullName}`}
                  onClick={() => openEmployee(employee.id)}
                  onKeyDown={(event) => {
                    if (event.target === event.currentTarget &&
                      (event.key === "Enter" || event.key === " ")) {
                      event.preventDefault();
                      openEmployee(employee.id);
                    }
                  }}
                >

                  <td>{employee.employeeCode}</td>

                  <td>{employee.fullName}</td>

                  <td>{employee.designation}</td>

                  <td>{employee.department}</td>

                  <td>{employee.workLocation}</td>

                  <td>
                    <span
                      className={
                        employee.employmentStatus === "ACTIVE"
                          ? "status active"
                          : "status inactive"
                      }
                    >
                      {employee.employmentStatus}
                    </span>
                  </td>

                  <td>
                    <button
                      type="button"
                      className="table-button employee-icon-button"
                      aria-label={`View ${employee.fullName}`}
                      title="View employee"
                      onClick={(event) => {
                        event.stopPropagation();
                        openEmployee(employee.id);
                      }}
                    >
                      <EmployeeActionIcon type="view" />
                    </button>

                    <button
                      type="button"
                      className="table-button employee-icon-button"
                      aria-label={`Edit ${employee.fullName}`}
                      title="Edit employee"
                      onClick={(event) => {
                        event.stopPropagation();
                        navigate(`/employees/${employee.id}/edit`);
                      }}
                    >
                      <EmployeeActionIcon type="edit" />
                    </button>

                    {employee.employmentStatus === "ACTIVE" && (
                      <button
                        type="button"
                        className="table-button deactivate-button"
                        aria-label={`Deactivate ${employee.fullName}`}
                        title="Deactivate employee"
                        onClick={(event) => {
                          event.stopPropagation();
                          handleDeactivate(employee);
                        }}
                      >
                        <EmployeeActionIcon type="deactivate" />
                      </button>
                    )}
                  </td>

                </tr>

              ))

            )}

          </tbody>

        </table>

      </div>

      <div className="employee-count">
        Showing {filteredEmployees.length} of {employees.length} employees
      </div>

    </main>
  );
}

function EmployeeActionIcon({ type }) {
  const iconContent = {
    view: (
      <>
        <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12Z" />
        <circle cx="12" cy="12" r="3" />
      </>
    ),
    edit: (
      <>
        <path d="m15 5 4 4" />
        <path d="M4 20h4l11-11a2.1 2.1 0 0 0-4-4L4 16v4Z" />
      </>
    ),
    deactivate: (
      <>
        <circle cx="12" cy="12" r="9" />
        <path d="m5.6 5.6 12.8 12.8" />
      </>
    ),
  }[type];

  return (
    <svg
      aria-hidden="true"
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      {iconContent}
    </svg>
  );
}

export default Employees;