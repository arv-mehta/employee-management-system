import { NavLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

function Sidebar() {

  const { user } = useAuth();

  const role = user?.role;

  const canManageEmployees =
    role === "SUPER_ADMIN" || role === "ADMIN";

  const canViewReports =
    role === "SUPER_ADMIN" || role === "ADMIN";

  return (
    <aside className="sidebar">

      <h2>BuildTrack</h2>

      <nav>

        <NavLink to="/">
          Dashboard
        </NavLink>

        {canManageEmployees && (
          <NavLink to="/employees">
            Employees
          </NavLink>
        )}

        <NavLink to="/attendance">
          Attendance
        </NavLink>

        <NavLink to="/leave">
          Leave
        </NavLink>

        <NavLink to="/documents">
          Documents
        </NavLink>

        {canViewReports && (
          <NavLink to="/reports">
            Reports
          </NavLink>
        )}

      </nav>

    </aside>
  );
}

export default Sidebar;