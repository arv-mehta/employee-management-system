import { useEffect, useState } from "react";
import api from "../services/api";

function EmployeeDashboard() {

    const [dashboard, setDashboard] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        fetchDashboard();
    }, []);

    const fetchDashboard = async () => {

        try {

            const response =
                await api.get("/dashboard/me");

            setDashboard(response.data);

        } catch (err) {

            console.error(
                "Failed to load employee dashboard:",
                err
            );

            setError(
                "Unable to load dashboard data."
            );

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

    return (
        <div className="dashboard-page">

            {/* Header */}

            <div className="dashboard-header">

                <div>

                    <h1>
                        Welcome, {dashboard.fullName}
                    </h1>

                    <p>
                        {dashboard.designation}
                        {" · "}
                        {dashboard.department}
                    </p>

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
                        Today's Attendance
                    </span>

                    <strong>
                        {formatAttendance(
                            dashboard.todayAttendance
                        )}
                    </strong>

                </div>


                <div className="dashboard-card">

                    <span className="card-label">
                        Attendance This Month
                    </span>

                    <strong>
                        {dashboard.attendanceDaysThisMonth}
                    </strong>

                </div>


                <div className="dashboard-card">

                    <span className="card-label">
                        Pending Leaves
                    </span>

                    <strong>
                        {dashboard.pendingLeaves}
                    </strong>

                </div>


                <div className="dashboard-card">

                    <span className="card-label">
                        Documents
                    </span>

                    <strong>
                        {dashboard.totalDocuments}
                    </strong>

                </div>

            </div>


            {/* Employee Information */}

            <div className="dashboard-grid">

                {/* Profile */}

                <section className="dashboard-panel">

                    <div className="panel-header">

                        <h2>My Profile</h2>

                        <span>
                            Employee Information
                        </span>

                    </div>

                    <div className="stats-list">

                        <div className="stats-row">

                            <span>
                                Employee Code
                            </span>

                            <strong>
                                {dashboard.employeeCode}
                            </strong>

                        </div>

                        <div className="stats-row">

                            <span>
                                Name
                            </span>

                            <strong>
                                {dashboard.fullName}
                            </strong>

                        </div>

                        <div className="stats-row">

                            <span>
                                Designation
                            </span>

                            <strong>
                                {dashboard.designation}
                            </strong>

                        </div>

                        <div className="stats-row">

                            <span>
                                Department
                            </span>

                            <strong>
                                {dashboard.department}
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
                                {dashboard.pendingLeaves}
                            </strong>

                        </div>

                        <div className="stats-row">

                            <span>
                                Approved
                            </span>

                            <strong>
                                {dashboard.approvedLeavesThisMonth}
                            </strong>

                        </div>

                    </div>

                </section>

            </div>

        </div>
    );
}

function formatAttendance(status) {

    switch (status) {

        case "PRESENT":
            return "Present";

        case "ABSENT":
            return "Absent";

        case "HALF_DAY":
            return "Half Day";

        case "LEAVE":
            return "On Leave";

        case "NOT_MARKED":
            return "Not Marked";

        default:
            return status;
    }
}

export default EmployeeDashboard;