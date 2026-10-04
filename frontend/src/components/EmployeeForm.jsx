import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import axios from "axios";

const API_URL = "http://localhost:8080/api/employees";

const emptyForm = {
  employeeCode: "",
  fullName: "",
  fatherName: "",
  dateOfBirth: "",
  gender: "",
  mobileNumber: "",
  email: "",
  currentAddress: "",
  permanentAddress: "",
  designation: "",
  department: "",
  skillSet: "",
  dateOfJoining: "",
  employmentStatus: "ACTIVE",
  reportingManager: "",
  workLocation: "",
  salary: "",
  salaryType: "MONTHLY"
};

function EmployeeForm({ employeeId }) {

  const navigate = useNavigate();
  const isEditMode = Boolean(employeeId);

  const [formData, setFormData] = useState(emptyForm);
  const [loading, setLoading] = useState(isEditMode);
  const [error, setError] = useState("");

  useEffect(() => {

    if (!isEditMode) {
      return;
    }

    const loadEmployee = async () => {

      try {

        const response = await axios.get(
          `${API_URL}/${employeeId}`
        );

        setFormData(response.data);

      } catch (error) {

        console.error(error);
        setError("Failed to load employee");

      } finally {

        setLoading(false);
      }
    };

    loadEmployee();

  }, [employeeId, isEditMode]);

  const handleChange = (event) => {

    const { name, value } = event.target;

    setFormData(previous => ({
      ...previous,
      [name]: value
    }));
  };

  const handleSubmit = async (event) => {

    event.preventDefault();
    setError("");

    try {

      const payload = {
        ...formData,
        salary: Number(formData.salary)
      };

      if (isEditMode) {

        await axios.put(
          `${API_URL}/${employeeId}`,
          payload
        );

      } else {

        await axios.post(
          API_URL,
          payload
        );
      }

      navigate(
        isEditMode
          ? `/employees/${employeeId}`
          : "/employees"
      );

    } catch (error) {

      console.error(error);

      setError(
        error.response?.data?.message ||
        "Failed to save employee"
      );
    }
  };

  if (loading) {
    return <main className="dashboard">Loading...</main>;
  }

  return (
    <main className="dashboard">

      <div className="page-header">
        <div>
          <h1>
            {isEditMode ? "Edit Employee" : "Add Employee"}
          </h1>

          <p>
            {isEditMode
              ? "Update employee information"
              : "Create a new employee record"}
          </p>
        </div>
      </div>

      {error && (
        <div className="error-message">
          {error}
        </div>
      )}

      <form
        className="employee-form"
        onSubmit={handleSubmit}
      >

        {/* Personal Information */}

        <section className="form-section">

          <h2>Personal Information</h2>

          <div className="form-grid">

            <FormField
              label="Employee Code *"
              name="employeeCode"
              value={formData.employeeCode}
              onChange={handleChange}
              required
            />

            <FormField
              label="Full Name *"
              name="fullName"
              value={formData.fullName}
              onChange={handleChange}
              required
            />

            <FormField
              label="Father's Name *"
              name="fatherName"
              value={formData.fatherName}
              onChange={handleChange}
              required
            />

            <FormField
              label="Date of Birth *"
              name="dateOfBirth"
              type="date"
              value={formData.dateOfBirth}
              onChange={handleChange}
              required
            />

            <div className="form-group">
              <label>Gender</label>

              <select
                name="gender"
                value={formData.gender}
                onChange={handleChange}
              >
                <option value="">Select</option>
                <option value="MALE">Male</option>
                <option value="FEMALE">Female</option>
                <option value="OTHER">Other</option>
              </select>
            </div>

            <FormField
              label="Mobile Number *"
              name="mobileNumber"
              value={formData.mobileNumber}
              onChange={handleChange}
              required
            />

            <FormField
              label="Email"
              name="email"
              type="email"
              value={formData.email}
              onChange={handleChange}
            />

          </div>

        </section>

        {/* Address */}

        <section className="form-section">

          <h2>Address</h2>

          <div className="form-grid">

            <FormTextArea
              label="Current Address *"
              name="currentAddress"
              value={formData.currentAddress}
              onChange={handleChange}
              required
            />

            <FormTextArea
              label="Permanent Address *"
              name="permanentAddress"
              value={formData.permanentAddress}
              onChange={handleChange}
              required
            />

          </div>

        </section>

        {/* Employment */}

        <section className="form-section">

          <h2>Employment Information</h2>

          <div className="form-grid">

            <FormField
              label="Designation *"
              name="designation"
              value={formData.designation}
              onChange={handleChange}
              required
            />

            <FormField
              label="Department *"
              name="department"
              value={formData.department}
              onChange={handleChange}
              required
            />

            <FormField
              label="Skill Set"
              name="skillSet"
              value={formData.skillSet}
              onChange={handleChange}
            />

            <FormField
              label="Date of Joining *"
              name="dateOfJoining"
              type="date"
              value={formData.dateOfJoining}
              onChange={handleChange}
              required
            />

            <FormField
              label="Reporting Manager"
              name="reportingManager"
              value={formData.reportingManager}
              onChange={handleChange}
            />

            <FormField
              label="Work Location"
              name="workLocation"
              value={formData.workLocation}
              onChange={handleChange}
            />

            <div className="form-group">
              <label>Employment Status *</label>

              <select
                name="employmentStatus"
                value={formData.employmentStatus}
                onChange={handleChange}
              >
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>

          </div>

        </section>

        {/* Compensation */}

        <section className="form-section">

          <h2>Compensation</h2>

          <div className="form-grid">

            <FormField
              label="Salary *"
              name="salary"
              type="number"
              value={formData.salary}
              onChange={handleChange}
              required
            />

            <div className="form-group">
              <label>Salary Type *</label>

              <select
                name="salaryType"
                value={formData.salaryType}
                onChange={handleChange}
              >
                <option value="MONTHLY">Monthly</option>
                <option value="DAILY">Daily</option>
              </select>
            </div>

          </div>

        </section>

        <div className="form-actions">

          <button
            type="button"
            className="secondary-button"
            onClick={() => navigate(
              isEditMode
                ? `/employees/${employeeId}`
                : "/employees"
            )}
          >
            Cancel
          </button>

          <button
            type="submit"
            className="primary-button"
          >
            {isEditMode ? "Save Changes" : "Create Employee"}
          </button>

        </div>

      </form>

    </main>
  );
}


function FormField({
  label,
  name,
  type = "text",
  value,
  onChange,
  required
}) {
  return (
    <div className="form-group">

      <label>{label}</label>

      <input
        type={type}
        name={name}
        value={value || ""}
        onChange={onChange}
        required={required}
      />

    </div>
  );
}


function FormTextArea({
  label,
  name,
  value,
  onChange,
  required
}) {
  return (
    <div className="form-group full-width">

      <label>{label}</label>

      <textarea
        name={name}
        value={value || ""}
        onChange={onChange}
        required={required}
      />

    </div>
  );
}

export default EmployeeForm;