import { NavLink } from "react-router-dom";

function Sidebar() {

  return (
    <aside className="sidebar">

      <h2>BuildTrack</h2>

      <nav>

        <NavLink to="/">
          Dashboard
        </NavLink>

        <NavLink to="/employees">
          Employees
        </NavLink>

        <NavLink to="/attendance">
          Attendance
        </NavLink>

        <NavLink to="/leave">
          Leave
        </NavLink>

        <NavLink to="/documents">
          Documents
        </NavLink>

        <NavLink to="/reports">
          Reports
        </NavLink>

      </nav>

    </aside>
  );
}

export default Sidebar;