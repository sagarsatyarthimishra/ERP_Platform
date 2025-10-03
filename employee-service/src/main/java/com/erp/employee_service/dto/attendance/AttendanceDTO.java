package com.erp.employee_service.dto.attendance;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AttendanceDTO {
    private LocalDate date;
    private String employeeId;
    private String employeeName;
    private String status; // You'll need to compute this based on entity data

    // attendance details
    private Long attendanceId;
    private Boolean overwritten;
    private Boolean late;
    private Boolean halfDay;

    private LocalTime clockInTime;
    private String clockInLocation;
    private String clockInWorkingFrom;

    private LocalTime clockOutTime;
    private String clockOutLocation;
    private String clockOutWorkingFrom;

    // marked by info
    private String markedById;
    private String markedByName;

    // flags
    private Boolean holiday = Boolean.FALSE;
    private Boolean leave = Boolean.FALSE;
    private Boolean isPresent = Boolean.FALSE;

    // Constructor from Entity
    public AttendanceDTO(com.erp.employee_service.entity.attendance.Attendance attendance) {
        this.date = attendance.getDate();

        // Map employee data
        if (attendance.getEmployee() != null) {
            this.employeeId = attendance.getEmployee().getEmployeeId(); // Assuming Employee has getEmployeeId()
            this.employeeName = attendance.getEmployee() + " " + attendance.getEmployee();
        }

        // Map status - you'll need to compute this based on your business logic
        this.status = computeStatus(attendance);

        this.attendanceId = attendance.getId();
        this.overwritten = attendance.getOverwritten();
        this.late = attendance.getLate();
        this.halfDay = attendance.getHalfDay();
        this.clockInTime = attendance.getClockInTime();
        this.clockInLocation = attendance.getClockInLocation();
        this.clockInWorkingFrom = attendance.getClockInWorkingFrom();
        this.clockOutTime = attendance.getClockOutTime();
        this.clockOutLocation = attendance.getClockOutLocation();
        this.clockOutWorkingFrom = attendance.getClockOutWorkingFrom();

        // Map marked by info
        if (attendance.getMarkedBy() != null) {
            this.markedById = attendance.getMarkedBy().getEmployeeId();
            this.markedByName = attendance.getMarkedBy() + " " + attendance.getMarkedBy();
        }

        // You'll need to set holiday and leave from external service or calculation
        this.holiday = Boolean.FALSE; // Set based on your logic
        this.leave = Boolean.FALSE;   // Set based on your logic
        this.isPresent = attendance.getIsPresent();
    }

    // Default constructor
    public AttendanceDTO() {
    }

    // Helper method to compute status
    private String computeStatus(com.erp.employee_service.entity.attendance.Attendance attendance) {
        if (Boolean.TRUE.equals(attendance.getOverwritten())) {
            return "PRESENT";
        }
        if (Boolean.TRUE.equals(attendance.getIsPresent())) {
            return "PRESENT";
        }
        // Add your logic for LEAVE, HOLIDAY, ABSENT based on other fields
        return "PRESENT"; // Default, adjust as needed
    }
}