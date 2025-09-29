package com.erp.project_service.mapper;

import com.erp.project_service.dto.task.TaskCreateRequest;
import com.erp.project_service.dto.task.TaskDto;
import com.erp.project_service.entity.Task;

public final class TaskMapper {
    private TaskMapper() {}

    public static Task toEntity(TaskCreateRequest r) {
        if (r == null) return null;
        Task t = Task.builder()
                .title(r.getTitle())
                .category(r.getCategory())
                .projectId(r.getProjectId())
                .startDate(r.getStartDate())
                .dueDate(r.getDueDate())
                .noDueDate(r.getNoDueDate() != null && r.getNoDueDate())
                .statusId(r.getStatusId())
                .assignedEmployeeIds(r.getAssignedEmployeeIds())
                .description(r.getDescription())
                .milestoneId(r.getMilestoneId())
                .priority(r.getPriority() == null ? com.erp.project_service.entity.TaskPriority.MEDIUM : com.erp.project_service.entity.TaskPriority.valueOf(r.getPriority()))
                .isPrivate(r.getIsPrivate() != null && r.getIsPrivate())
                .timeEstimateMinutes(r.getTimeEstimateMinutes())
                .isDependent(r.getIsDependent() != null && r.getIsDependent())
                .dependentTaskId(r.getDependentTaskId())
                .build();
        return t;
    }

    public static TaskDto toDto(Task e) {
        if (e == null) return null;
        TaskDto d = new TaskDto();
        d.setId(e.getId());
        d.setTitle(e.getTitle());
        d.setCategory(e.getCategory());
        d.setProjectId(e.getProjectId());
        d.setStartDate(e.getStartDate());
        d.setDueDate(e.getDueDate());
        d.setNoDueDate(e.isNoDueDate());
        d.setStatusId(e.getStatusId());
        d.setStatusEnum(e.getStatusEnum());
        d.setAssignedEmployeeIds(e.getAssignedEmployeeIds());
        d.setDescription(e.getDescription());
        // labels, attachments, milestone, assignedEmployees must be set by service after fetching related data
        d.setMilestoneId(e.getMilestoneId());
        d.setPriority(e.getPriority() == null ? null : e.getPriority().name());
        d.setIsPrivate(e.isPrivate());
        d.setTimeEstimateMinutes(e.getTimeEstimateMinutes());
        d.setIsDependent(e.isDependent());
        d.setDependentTaskId(e.getDependentTaskId());
        d.setCreatedBy(e.getCreatedBy());
        d.setCreatedAt(e.getCreatedAt());
        d.setUpdatedBy(e.getUpdatedBy());
        d.setUpdatedAt(e.getUpdatedAt());
        return d;
    }
}
