import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import api from "../services/api";
import BankDetails from "./BankDetails";

function EmployeeDetails() {

  const { id } = useParams();
  const navigate = useNavigate();

  const [employee, setEmployee] = useState(null);
  const [activeTab, setActiveTab] = useState("profile");

  useEffect(() => {
    let active = true;

    api.get(`/employees/${id}`)
      .then((response) => {
        if (active) {
          setEmployee(response.data);
        }
      })
      .catch((error) => {
        console.error("Failed to load employee", error);
      });

    return () => {
      active = false;
    };
  }, [id]);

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

      <div className="employee-details-tabs" role="tablist" aria-label="Employee information">
        <button
          id="employee-profile-tab"
          className={activeTab === "profile" ? "is-active" : ""}
          type="button"
          role="tab"
          aria-selected={activeTab === "profile"}
          aria-controls="employee-profile-panel"
          onClick={() => setActiveTab("profile")}
        >
          Profile
        </button>
        <button
          id="employee-bank-tab"
          className={activeTab === "bank" ? "is-active" : ""}
          type="button"
          role="tab"
          aria-selected={activeTab === "bank"}
          aria-controls="employee-bank-panel"
          onClick={() => setActiveTab("bank")}
        >
          Bank Details
        </button>
      </div>

      <div
        id="employee-profile-panel"
        role="tabpanel"
        aria-labelledby="employee-profile-tab"
        hidden={activeTab !== "profile"}
      >
        {activeTab === "profile" && (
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
              <Detail label="Current Address" value={employee.currentAddress} />
              <Detail label="Permanent Address" value={employee.permanentAddress} />
            </section>

            <section className="details-card">
              <h2>Compensation</h2>
              <Detail label="Salary" value={employee.salary} />
              <Detail label="Salary Type" value={employee.salaryType} />
            </section>
          </div>
        )}
      </div>

      <div
        id="employee-bank-panel"
        role="tabpanel"
        aria-labelledby="employee-bank-tab"
        hidden={activeTab !== "bank"}
      >
        {activeTab === "bank" && <BankDetails readOnly />}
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