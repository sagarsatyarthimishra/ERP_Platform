package com.erp.project_service.dto.task;

import com.erp.project_service.dto.common.EmployeeMetaDto;
import com.erp.project_service.dto.file.FileMetaDto;
import com.erp.project_service.dto.milestone.MilestoneDto;
import jakarta.persistence.Column;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Data
public class TaskDto {
    private Long id;
    private String title;
    private String category;
    private Long projectId;
    private LocalDate startDate;
    private LocalDate dueDate;
    private Boolean noDueDate;
    private Long statusId;
    private String statusEnum;
    private Set<String> assignedEmployeeIds;
    private List<EmployeeMetaDto> assignedEmployees; // enriched by service
    private String description;
    private List<com.erp.project_service.dto.task.LabelDto> labels;
    private MilestoneDto milestone;
    private Long milestoneId;
    private String priority;
    private Boolean isPrivate;
    private Integer timeEstimateMinutes;
    private Boolean isDependent;
    private Long dependentTaskId;
    private List<FileMetaDto> attachments;
    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;
}
