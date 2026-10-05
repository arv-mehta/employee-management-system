import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import axios from "axios";

function EmployeeDetails() {

  const { id } = useParams();
  const navigate = useNavigate();

  const [employee, setEmployee] = useState(null);

  useEffect(() => {
    loadEmployee();
  }, [id]);

  const loadEmployee = async () => {
    try {
      const response = await axios.get(
        `http://localhost:8080/api/employees/${id}`
      );

      setEmployee(response.data);

    } catch (error) {
      console.error("Failed to load employee", error);
    }
  };

  if (!employee) {
    return <main className="dashboard">Loading...</main>;
  }

  return (
    <main className="dashboard">

      <div className="page-header">

        <div>
          <h1>{employee.fullName}</h1>
          <p>{employee.employeeCode}</p>
        </div>

        <button
          className="primary-button"
          onClick={() => navigate(`/employees/${id}/edit`)}
        >
          Edit Employee
        </button>

      </div>

      <div className="details-grid">

        <section className="details-card">
          <h2>Personal Information</h2>

          <Detail label="Full Name" value={employee.fullName} />
          <Detail label="Father's Name" value={employee.fatherName} />
          <Detail label="Date of Birth" value={employee.dateOfBirth} />
          <Detail label="Gender" value={employee.gender} />
          <Detail label="Mobile" value={employee.mobileNumber} />
          <Detail label="Email" value={employee.email} />
        </section>

        <section className="details-card">
          <h2>Employment Information</h2>

          <Detail label="Employee Code" value={employee.employeeCode} />
          <Detail label="Designation" value={employee.designation} />
          <Detail label="Department" value={employee.department} />
          <Detail label="Skill Set" value={employee.skillSet} />
          <Detail label="Joining Date" value={employee.dateOfJoining} />
          <Detail label="Status" value={employee.employmentStatus} />
          <Detail label="Reporting Manager" value={employee.reportingManager} />
          <Detail label="Work Location" value={employee.workLocation} />
        </section>

        <section className="details-card">
          <h2>Address</h2>

          <Detail
            label="Current Address"
            value={employee.currentAddress}
          />

          <Detail
            label="Permanent Address"
            value={employee.permanentAddress}
          />
        </section>

        <section className="details-card">
          <h2>Compensation</h2>

          <Detail label="Salary" value={employee.salary} />
          <Detail label="Salary Type" value={employee.salaryType} />
        </section>

      </div>

    </main>
  );
}

function Detail({ label, value }) {
  return (
    <div className="detail-row">
      <span>{label}</span>
      <strong>{value || "-"}</strong>
    </div>
  );
}

export default EmployeeDetails;