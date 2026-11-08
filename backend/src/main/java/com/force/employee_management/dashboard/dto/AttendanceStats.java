package com.force.employee_management.dashboard.dto;

public class AttendanceStats {

    private long present;
    private long absent;
    private long halfDay;
    private long leave;
    private long notMarked;

    // Generate getters/setters using IntelliJ

    public AttendanceStats() {
    }

    public AttendanceStats(
            long present,
            long absent,
            long halfDay,
            long leave,
            long notMarked
    ) {
        this.present = present;
        this.absent = absent;
        this.halfDay = halfDay;
        this.leave = leave;
        this.notMarked = notMarked;
    }

    public long getPresent() {
        return present;
    }

    public void setPresent(long present) {
        this.present = present;
    }

    public long getAbsent() {
        return absent;
    }

    public void setAbsent(long absent) {
        this.absent = absent;
    }

    public long getHalfDay() {
        return halfDay;
    }

    public void setHalfDay(long halfDay) {
        this.halfDay = halfDay;
    }

    public long getLeave() {
        return leave;
    }

    public void setLeave(long leave) {
        this.leave = leave;
    }

    public long getNotMarked() {
        return notMarked;
    }

    public void setNotMarked(long notMarked) {
        this.notMarked = notMarked;
    }
}