import { useEffect, useState } from "react";
import axios from "axios";
import { useNavigate } from "react-router-dom";
import { getEmployees } from "../services/employeeService";

function Employees() {
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);

  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [departmentFilter, setDepartmentFilter] = useState("ALL");

  const navigate = useNavigate();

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
    await axios.patch(
        `http://localhost:8080/api/employees/${employee.id}/deactivate`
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

                <tr key={employee.id}>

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
                        className="table-button"
                        onClick={() => navigate(`/employees/${employee.id}`)}
                    >
                        View
                    </button>

                    <button
                        className="table-button"
                        onClick={() => navigate(`/employees/${employee.id}/edit`)}
                    >
                        Edit
                    </button>

                    {employee.employmentStatus === "ACTIVE" && (
                        <button
                        className="table-button deactivate-button"
                        onClick={() => handleDeactivate(employee)}
                        >
                        Deactivate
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

export default Employees;