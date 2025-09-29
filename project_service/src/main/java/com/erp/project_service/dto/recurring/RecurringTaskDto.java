package com.erp.project_service.dto.recurring;

import com.erp.project_service.dto.common.EmployeeMetaDto;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Data
public class RecurringTaskDto {
    private Long id;
    private String title;
    private Long projectId;
    private String category;
    private LocalDate startDate;
    private LocalDate dueDate;
    private Boolean noDueDate;
    private Long statusId;
    private Set<String> assignedEmployeeIds;
    private List<EmployeeMetaDto> assignedEmployees; // enriched by service
    private String description;
    private Long milestoneId;
    private String priority;
    private Boolean isPrivate;

    // recurrence
    private Boolean repeatFlag;
    private Integer repeatEvery;
    private String repeatUnit;
    private Integer cycle;
    private String recurringStatus;
    private String createdBy;
    private Instant createdAt;
}
