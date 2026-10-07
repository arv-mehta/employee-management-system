import { BrowserRouter, Routes, Route } from "react-router-dom";

import "./styles/globals.css";
import "./styles/components.css";
import "./styles/pages.css";

import Sidebar from "./components/Sidebar";
import Header from "./components/Header";

import Dashboard from "./pages/Dashboard";
import Employees from "./pages/Employees";
import AddEmployee from "./pages/AddEmployee";
import EmployeeDetails from "./pages/EmployeeDetails";
import EditEmployee from "./pages/EditEmployee";

import Attendance from "./pages/Attendance";
import Leave from "./pages/Leave";
import Documents from "./pages/Documents";
import Reports from "./pages/Reports";

import Login from "./pages/Login";
import ProtectedRoute from "./components/ProtectedRoute";

function AppLayout() {
    return (
        <div className="app">

            <Sidebar />

            <div className="main">

                <Header />

                <Routes>

                    <Route path="/" element={<Dashboard />} />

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

                    <Route
                        path="/reports"
                        element={<Reports />}
                    />

                </Routes>

            </div>

        </div>
    );
}

function App() {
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
                        element={<AppLayout />}
                    />

                </Route>

            </Routes>

        </BrowserRouter>
    );
}

export default App;