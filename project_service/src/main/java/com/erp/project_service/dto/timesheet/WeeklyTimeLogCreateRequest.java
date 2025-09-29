package com.erp.project_service.dto.timesheet;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class WeeklyTimeLogCreateRequest {
    @NotNull
    private String employeeId;
    private Long projectId;
    private Long taskId;
    @NotNull
    private LocalDate weekStartDate; // e.g., Monday
    // hours per day 0-24
    private Integer day1Hours;
    private Integer day2Hours;
    private Integer day3Hours;
    private Integer day4Hours;
    private Integer day5Hours;
    private Integer day6Hours;
    private Integer day7Hours;
}
