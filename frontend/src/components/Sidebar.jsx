import { NavLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import NavigationIcon from "./NavigationIcon";

function Sidebar({ isOpen, onClose }) {

  const { user } = useAuth();

  const role = user?.role;

  const canManageEmployees =
    role === "SUPER_ADMIN" || role === "ADMIN";

  const canViewReports =
    role === "SUPER_ADMIN" || role === "ADMIN";

  const isEmployee = role === "EMPLOYEE";

  return (
    <aside className={`sidebar${isOpen ? " is-open" : ""}`}>

      <NavLink className="brand" to="/" onClick={onClose}>
        <span className="brand-mark" aria-hidden="true">
          <NavigationIcon name="building" />
        </span>
        <span>
          <strong>BuildTrack</strong>
          <small>WORKFORCE</small>
        </span>
      </NavLink>

      <div className="sidebar-section-label">Workspace</div>

      <nav aria-label="Main navigation">

        <NavLink to="/" end onClick={onClose}>
          <NavigationIcon name="dashboard" />
          <span>Dashboard</span>
        </NavLink>

        {canManageEmployees && (
          <NavLink to="/employees" onClick={onClose}>
            <NavigationIcon name="employees" />
            <span>Employees</span>
          </NavLink>
        )}

        {isEmployee && (
          <NavLink to="/my-salary" onClick={onClose}>
            <NavigationIcon name="reports" />
            <span>Salary Structure</span>
          </NavLink>
        )}

        {isEmployee && (
          <NavLink to="/my-payslips" onClick={onClose}>
            <NavigationIcon name="reports" />
            <span>My Payslips</span>
          </NavLink>
        )}

        {canManageEmployees && (
          <NavLink to="/payroll" onClick={onClose}>
            <NavigationIcon name="reports" />
            <span>Salary Structures</span>
          </NavLink>
        )}

        {canManageEmployees && (
          <NavLink to="/payroll-runs" onClick={onClose}>
            <NavigationIcon name="reports" />
            <span>Payroll Runs</span>
          </NavLink>
        )}

        {isEmployee && (
          <NavLink to="/bank-details" onClick={onClose}>
            <NavigationIcon name="documents" />
            <span>Bank Details</span>
          </NavLink>
        )}

        <NavLink to="/attendance" onClick={onClose}>
          <NavigationIcon name="attendance" />
          <span>Attendance</span>
        </NavLink>

        <NavLink to="/leave" onClick={onClose}>
          <NavigationIcon name="leave" />
          <span>Leave</span>
        </NavLink>

        <NavLink to="/documents" onClick={onClose}>
          <NavigationIcon name="documents" />
          <span>Documents</span>
        </NavLink>

        {canViewReports && (
          <NavLink to="/reports" onClick={onClose}>
            <NavigationIcon name="reports" />
            <span>Reports</span>
          </NavLink>
        )}

        {canManageEmployees && (
          <NavLink to="/payroll-settings" onClick={onClose}>
            <NavigationIcon name="reports" />
            <span>Payroll Settings</span>
          </NavLink>
        )}

      </nav>

      <div className="sidebar-footer">
        <span className="sidebar-footer-dot" />
        <span>People, at work.</span>
      </div>

    </aside>
  );
}

export default Sidebar;