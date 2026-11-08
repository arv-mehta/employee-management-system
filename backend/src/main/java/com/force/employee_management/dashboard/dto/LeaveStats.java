package com.force.employee_management.dashboard.dto;

public class LeaveStats {

    private long pending;
    private long approvedThisMonth;
    private long rejectedThisMonth;

    // Generate getters/setters using IntelliJ

    public LeaveStats() {
    }

    public LeaveStats(
            long pending,
            long approvedThisMonth,
            long rejectedThisMonth
    ) {
        this.pending = pending;
        this.approvedThisMonth = approvedThisMonth;
        this.rejectedThisMonth = rejectedThisMonth;
    }

    public long getPending() {
        return pending;
    }

    public void setPending(long pending) {
        this.pending = pending;
    }

    public long getApprovedThisMonth() {
        return approvedThisMonth;
    }

    public void setApprovedThisMonth(long approvedThisMonth) {
        this.approvedThisMonth = approvedThisMonth;
    }

    public long getRejectedThisMonth() {
        return rejectedThisMonth;
    }

    public void setRejectedThisMonth(long rejectedThisMonth) {
        this.rejectedThisMonth = rejectedThisMonth;
    }
}