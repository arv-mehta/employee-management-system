import { useEffect, useState } from "react";
import { getEmployees } from "../services/employeeService";

function Dashboard() {

  const [employees, setEmployees] = useState([]);

  useEffect(() => {
    loadEmployees();
  }, []);

  const loadEmployees = async () => {
    try {
      const data = await getEmployees();
      setEmployees(data);
    } catch (error) {
      console.error("Failed to load employees", error);
    }
  };

  const totalEmployees = employees.length;

  const activeEmployees = employees.filter(
    employee => employee.employmentStatus === "ACTIVE"
  ).length;

  const inactiveEmployees = employees.filter(
    employee => employee.employmentStatus === "INACTIVE"
  ).length;

  return (
    <main className="dashboard">

      <h1>Welcome to BuildTrack</h1>

      <div className="stats">

        <div className="card">
          <h3>Total Employees</h3>
          <p>{totalEmployees}</p>
        </div>

        <div className="card">
          <h3>Active Employees</h3>
          <p>{activeEmployees}</p>
        </div>

        <div className="card">
          <h3>On Leave</h3>
          <p>0</p>
        </div>

        <div className="card">
          <h3>Inactive</h3>
          <p>{inactiveEmployees}</p>
        </div>

      </div>

    </main>
  );
}

export default Dashboard;