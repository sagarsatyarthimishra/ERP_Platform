package com.erp.project_service.dto.timesheet;

import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class TimeLogDto {
    private Long id;
    private Long projectId;
    private Long taskId;
    private String employeeId;
    private LocalDate startDate;
    private LocalTime startTime;
    private LocalDate endDate;
    private LocalTime endTime;
    private String memo;
    private Long durationMinutes;
    private String createdBy;
    private Instant createdAt;
}
