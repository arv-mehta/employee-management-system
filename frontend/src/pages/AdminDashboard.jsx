import { useEffect, useState } from "react";
import api from "../services/api";

function AdminDashboard() {

    const [dashboard, setDashboard] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        fetchDashboard();
    }, []);

    const fetchDashboard = async () => {
        try {
            const response = await api.get("/dashboard");
            setDashboard(response.data);
        } catch (err) {
            console.error("Failed to load dashboard:", err);
            setError("Unable to load dashboard data.");
        } finally {
            setLoading(false);
        }
    };

    if (loading) {
        return (
            <div className="dashboard-page">
                <div className="dashboard-loading">
                    Loading dashboard...
                </div>
            </div>
        );
    }

    if (error) {
        return (
            <div className="dashboard-page">
                <div className="dashboard-error">
                    {error}
                </div>
            </div>
        );
    }

    const {
        employeeStats,
        attendanceStats,
        leaveStats,
        departmentBreakdown,
        designationBreakdown
    } = dashboard;

    return (
        <div className="dashboard-page">

            <div className="dashboard-header">
                <div>
                    <h1>Dashboard</h1>
                    <p>Overview of your workforce</p>
                </div>

                <button
                    className="dashboard-refresh"
                    onClick={fetchDashboard}
                >
                    Refresh
                </button>
            </div>

            {/* Employee Statistics */}

            <div className="dashboard-cards">

                <div className="dashboard-card">
                    <span className="card-label">
                        Total Employees
                    </span>

                    <strong>
                        {employeeStats.total}
                    </strong>
                </div>

                <div className="dashboard-card">
                    <span className="card-label">
                        Active Employees
                    </span>

                    <strong>
                        {employeeStats.active}
                    </strong>
                </div>

                <div className="dashboard-card">
                    <span className="card-label">
                        Inactive Employees
                    </span>

                    <strong>
                        {employeeStats.inactive}
                    </strong>
                </div>

                <div className="dashboard-card">
                    <span className="card-label">
                        On Leave Today
                    </span>

                    <strong>
                        {employeeStats.onLeaveToday}
                    </strong>
                </div>

            </div>

            {/* Main Dashboard Grid */}

            <div className="dashboard-grid">

                {/* Attendance */}

                <section className="dashboard-panel">

                    <div className="panel-header">

                        <h2>Today's Attendance</h2>

                        <span>
                            {new Date().toLocaleDateString()}
                        </span>

                    </div>

                    <div className="stats-list">

                        <div className="stats-row">
                            <span>Present</span>
                            <strong>
                                {attendanceStats.present}
                            </strong>
                        </div>

                        <div className="stats-row">
                            <span>Absent</span>
                            <strong>
                                {attendanceStats.absent}
                            </strong>
                        </div>

                        <div className="stats-row">
                            <span>Half Day</span>
                            <strong>
                                {attendanceStats.halfDay}
                            </strong>
                        </div>

                        <div className="stats-row">
                            <span>Leave</span>
                            <strong>
                                {attendanceStats.leave}
                            </strong>
                        </div>

                        <div className="stats-row">
                            <span>Not Marked</span>
                            <strong>
                                {attendanceStats.notMarked}
                            </strong>
                        </div>

                    </div>

                </section>

                {/* Leave */}

                <section className="dashboard-panel">

                    <div className="panel-header">

                        <h2>Leave Overview</h2>

                        <span>
                            This Month
                        </span>

                    </div>

                    <div className="stats-list">

                        <div className="stats-row">

                            <span>
                                Pending Requests
                            </span>

                            <strong>
                                {leaveStats.pending}
                            </strong>

                        </div>

                        <div className="stats-row">

                            <span>
                                Approved
                            </span>

                            <strong>
                                {leaveStats.approvedThisMonth}
                            </strong>

                        </div>

                        <div className="stats-row">

                            <span>
                                Rejected
                            </span>

                            <strong>
                                {leaveStats.rejectedThisMonth}
                            </strong>

                        </div>

                    </div>

                </section>

                {/* Department */}

                <section className="dashboard-panel">

                    <div className="panel-header">

                        <h2>
                            Employees by Department
                        </h2>

                    </div>

                    <BreakdownList
                        data={departmentBreakdown}
                    />

                </section>

                {/* Designation */}

                <section className="dashboard-panel">

                    <div className="panel-header">

                        <h2>
                            Employees by Designation
                        </h2>

                    </div>

                    <BreakdownList
                        data={designationBreakdown}
                    />

                </section>

            </div>

        </div>
    );
}

function BreakdownList({ data }) {

    const entries = Object.entries(data);

    if (entries.length === 0) {
        return (
            <div className="empty-breakdown">
                No data available
            </div>
        );
    }

    const maxValue = Math.max(
        ...entries.map(([, value]) => value)
    );

    return (
        <div className="breakdown-list">

            {entries.map(([name, value]) => (

                <div
                    className="breakdown-item"
                    key={name}
                >

                    <div className="breakdown-label">

                        <span>{name}</span>

                        <strong>{value}</strong>

                    </div>

                    <div className="breakdown-bar">

                        <div
                            className="breakdown-bar-fill"
                            style={{
                                width:
                                    `${(value / maxValue) * 100}%`
                            }}
                        />

                    </div>

                </div>

            ))}

        </div>
    );
}

export default AdminDashboard;