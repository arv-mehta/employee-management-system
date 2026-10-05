package com.force.employee_management.dashboard.dto;

public class EmployeeStats {

    private long total;
    private long active;
    private long inactive;
    private long onLeaveToday;

    // Generate getters/setters using IntelliJ

    public EmployeeStats() {
    }

    public EmployeeStats(long total, long active, long inactive, long onLeaveToday) {
        this.total = total;
        this.active = active;
        this.inactive = inactive;
        this.onLeaveToday = onLeaveToday;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getActive() {
        return active;
    }

    public void setActive(long active) {
        this.active = active;
    }

    public long getInactive() {
        return inactive;
    }

    public long getOnLeaveToday() {
        return onLeaveToday;
    }

    public void setOnLeaveToday(long onLeaveToday) {
        this.onLeaveToday = onLeaveToday;
    }

    public void setInactive(long inactive) {
        this.inactive = inactive;
    }
}