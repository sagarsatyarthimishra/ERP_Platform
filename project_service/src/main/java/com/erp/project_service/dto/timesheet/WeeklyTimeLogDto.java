package com.erp.project_service.dto.timesheet;

import com.erp.project_service.dto.common.EmployeeMetaDto;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
public class WeeklyTimeLogDto {
    private Long id;
    private String employeeId;
    private List<EmployeeMetaDto> employees;
    private Long taskId;
    private LocalDate weekStartDate;
    private Integer day1Hours;
    private Integer day2Hours;
    private Integer day3Hours;
    private Integer day4Hours;
    private Integer day5Hours;
    private Integer day6Hours;
    private Integer day7Hours;
    private Integer totalHours;
    private String createdBy;
    private Instant createdAt;
}
