import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

function Header() {
  const {user, logout} = useAuth();
  const navigate = useNavigate();

  const handleLogout = ()=>{
    logout();
    navigate("/login", {replace: true});
  };

  return (
    <header className="header">
      <h2>Dashboard</h2>

      <div className="user">
        <span>
          {user?.username || "User"}
        </span>
        <span>
          {user?.role || ""}
        </span>
        <button onClick={handleLogout}>
          Logout
        </button>
      </div>
    </header>
  );
}

export default Header;