import { useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import NavigationIcon from "./NavigationIcon";

function Header({ theme, onThemeChange, onMenuClick }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();

  const pageTitle = ({
    "/": "Dashboard",
    "/employees": "Employees",
    "/employees/add": "Add employee",
    "/attendance": "Attendance",
    "/leave": "Leave",
    "/documents": "Documents",
    "/reports": "Reports",
  }[pathname] || (
    pathname.startsWith("/employees/")
      ? pathname.endsWith("/edit")
        ? "Edit employee"
        : "Employee details"
      : "BuildTrack"
  ));

  const handleLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <header className="header">
      <div className="header-heading">
        <button
          className="menu-button"
          type="button"
          aria-label="Open navigation"
          onClick={onMenuClick}
        >
          <NavigationIcon name="menu" />
        </button>
        <h1>{pageTitle}</h1>
      </div>

      <div className="header-actions">
        <label className="theme-control">
          <NavigationIcon name="theme" />
          <span className="sr-only">Color theme</span>
          <select
            aria-label="Color theme"
            value={theme}
            onChange={(event) => onThemeChange(event.target.value)}
          >
            <option value="system">System</option>
            <option value="light">Light</option>
            <option value="dark">Dark</option>
          </select>
        </label>

        <div className="user">
          <span className="user-avatar" aria-hidden="true">
            {(user?.username || "U").slice(0, 1).toUpperCase()}
          </span>
          <span className="user-details">
            <strong>{user?.username || "User"}</strong>
            <small>{user?.role?.replaceAll("_", " ") || "Member"}</small>
          </span>
        </div>

        <button className="logout-button" onClick={handleLogout}>
          <NavigationIcon name="logout" />
          <span>Sign out</span>
        </button>
      </div>
    </header>
  );
}

export default Header;