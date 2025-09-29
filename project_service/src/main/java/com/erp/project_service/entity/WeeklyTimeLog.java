package com.erp.project_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.Map;

@Entity
@Table(name = "weekly_time_logs", indexes = {
        @Index(name = "idx_weekly_timelog_employee", columnList = "employee_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WeeklyTimeLog extends BaseAuditable {

    @Column(name = "employee_id", length = 50, nullable = false)
    private String employeeId;

    // store project/task reference optionally
    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "task_id")
    private Long taskId;

    // Start date of the week (e.g., monday)
    @Column(name = "week_start_date")
    private LocalDate weekStartDate;

    // We will store daily hours as JSON or KEY-VALUE (for portability use JSON string or a mapping table)
    // Using a JSON string column (requires DB support) OR use 7 columns day1..day7
    @Column(name = "day1_hours")
    private Integer day1Hours;
    @Column(name = "day2_hours")
    private Integer day2Hours;
    @Column(name = "day3_hours")
    private Integer day3Hours;
    @Column(name = "day4_hours")
    private Integer day4Hours;
    @Column(name = "day5_hours")
    private Integer day5Hours;
    @Column(name = "day6_hours")
    private Integer day6Hours;
    @Column(name = "day7_hours")
    private Integer day7Hours;

    // computed total for quick queries
    @Column(name = "total_hours")
    private Integer totalHours;
}
