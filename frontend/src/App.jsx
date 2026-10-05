// import "./App.css";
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

function App() {
  return (
    <BrowserRouter>

      <div className="app">

        <Sidebar />

        <div className="main">

          <Header />

          <Routes>

            <Route path="/" element={<Dashboard />} />
            <Route path="/employees" element={<Employees />} />
            <Route path="/employees/add" element={<AddEmployee />} />
            <Route path="/employees/:id" element={<EmployeeDetails />}/>
            <Route path="/employees/:id/edit" element={<EditEmployee />}/>

            <Route path="/attendance" element={<Attendance />} />
            <Route path="/leave" element={<Leave />} />
            <Route path="/documents" element={<Documents />} />
            <Route path="/reports" element={<Reports />} />
          </Routes>

        </div>

      </div>

    </BrowserRouter>
  );
}

export default App;