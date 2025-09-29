package com.erp.project_service.dto.recurring;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
public class RecurringTaskCreateRequest {
    @NotBlank
    private String title;

    @NotNull
    private Long projectId;

    private String category;
    private LocalDate startDate;
    private LocalDate dueDate;
    private Boolean noDueDate = false;
    private Long statusId;
    private Set<String> assignedEmployeeIds;
    private String description;
    private Long milestoneId;
    private String priority;
    private Boolean isPrivate = false;

    // recurrence
    private Boolean repeatFlag = false;
    private Integer repeatEvery;
    private String repeatUnit; // DAY, WEEK, MONTH, YEAR
    private Integer cycle;
}
