import { useEffect, useState } from "react";
import { BrowserRouter, Routes, Route } from "react-router-dom";

import "./styles/globals.css";
import "./styles/components.css";
import "./styles/pages.css";
import "./styles/login.css";

import Sidebar from "./components/Sidebar";
import Header from "./components/Header";

import Dashboard from "./pages/Dashboard";
import Employees from "./pages/Employees";
import AddEmployee from "./pages/AddEmployee";
import EmployeeDetails from "./pages/EmployeeDetails";
import EditEmployee from "./pages/EditEmployee";
import BankDetails from "./pages/BankDetails";
import SalaryPage from "./pages/SalaryPage";

import Attendance from "./pages/Attendance";
import Leave from "./pages/Leave";
import Documents from "./pages/Documents";
import Reports from "./pages/Reports";
import PayrollSettings from "./pages/PayrollSettings";
import PayrollRuns from "./pages/PayrollRuns";
import MyPayslips from "./pages/MyPayslips";

import Login from "./pages/Login";
import AccessDenied from "./pages/AccessDenied";
import ProtectedRoute from "./components/ProtectedRoute";
import RoleRoute from "./components/RoleRoute";

const ADMIN_ROLES = ["SUPER_ADMIN", "ADMIN"];

function AppLayout({ theme, onThemeChange }) {
    const [sidebarOpen, setSidebarOpen] = useState(false);

    return (
        <div className="app">

            <Sidebar
                isOpen={sidebarOpen}
                onClose={() => setSidebarOpen(false)}
            />
            {sidebarOpen && (
                <button
                    className="sidebar-backdrop"
                    aria-label="Close navigation"
                    onClick={() => setSidebarOpen(false)}
                />
            )}

            <div className="main">

                <Header
                    theme={theme}
                    onThemeChange={onThemeChange}
                    onMenuClick={() => setSidebarOpen(true)}
                />

                <Routes>

                    <Route path="/" element={<Dashboard />} />

                    <Route element={<RoleRoute allowedRoles={ADMIN_ROLES} />}>
                        <Route path="/payroll" element={<SalaryPage />} />
                        <Route path="/payroll-runs" element={<PayrollRuns />} />
                        <Route
                            path="/employees"
                            element={<Employees />}
                        />

                        <Route
                            path="/employees/add"
                            element={<AddEmployee />}
                        />

                        <Route
                            path="/employees/:id"
                            element={<EmployeeDetails />}
                        />

                        <Route
                            path="/employees/:id/edit"
                            element={<EditEmployee />}
                        />

                        <Route
                            path="/reports"
                            element={<Reports />}
                        />

                        <Route
                            path="/payroll-settings"
                            element={<PayrollSettings />}
                        />
                    </Route>

                    <Route
                        path="/attendance"
                        element={<Attendance />}
                    />

                    <Route
                        path="/leave"
                        element={<Leave />}
                    />

                    <Route
                        path="/documents"
                        element={<Documents />}
                    />

                    <Route element={<RoleRoute allowedRoles={["EMPLOYEE"]} />}>
                        <Route path="/my-salary" element={<SalaryPage />} />
                        <Route path="/my-payslips" element={<MyPayslips />} />
                        <Route
                            path="/bank-details"
                            element={<BankDetails />}
                        />
                    </Route>

                    <Route
                        path="/access-denied"
                        element={<AccessDenied />}
                    />

                </Routes>

            </div>

        </div>
    );
}

function App() {
    const [theme, setTheme] = useState(() => {
        const savedTheme = localStorage.getItem("buildtrack-theme");
        return ["light", "dark", "system"].includes(savedTheme)
            ? savedTheme
            : "system";
    });

    useEffect(() => {
        document.documentElement.dataset.theme = theme;
        localStorage.setItem("buildtrack-theme", theme);
    }, [theme]);

    return (
        <BrowserRouter>

            <Routes>

                <Route
                    path="/login"
                    element={<Login />}
                />

                <Route element={<ProtectedRoute />}>

                    <Route
                        path="/*"
                        element={
                            <AppLayout
                                theme={theme}
                                onThemeChange={setTheme}
                            />
                        }
                    />

                </Route>

            </Routes>

        </BrowserRouter>
    );
}

export default App;