package com.erp.project_service.dto.timesheet;

import com.erp.project_service.dto.common.EmployeeMetaDto;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
public class TimeLogDto {
    private Long id;
    private Long projectId;
    private String projectShortCode; // ✅ NEW FIELD
    private Long taskId;
    private String employeeId;
    private List<EmployeeMetaDto> employees;
    private LocalDate startDate;
    private LocalTime startTime;
    private LocalDate endDate;
    private LocalTime endTime;
    private String memo;
    private Long durationHours;
    private String createdBy;
    private Instant createdAt;
}
