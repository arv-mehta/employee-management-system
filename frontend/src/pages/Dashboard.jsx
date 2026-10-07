
import { useAuth } from "../context/AuthContext";
import AdminDashboard from "./AdminDashboard";
import EmployeeDashboard from "./EmployeeDashboard";

function Dashboard() {

    const { user } = useAuth();

    if (user?.role === "EMPLOYEE") {
        return <EmployeeDashboard />;
    }

    return <AdminDashboard />;
}

export default Dashboard;