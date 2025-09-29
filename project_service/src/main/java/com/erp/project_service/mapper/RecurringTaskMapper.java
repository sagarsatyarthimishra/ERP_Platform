package com.erp.project_service.mapper;

import com.erp.project_service.dto.recurring.RecurringTaskCreateRequest;
import com.erp.project_service.dto.recurring.RecurringTaskDto;
import com.erp.project_service.entity.RecurringTask;

public final class RecurringTaskMapper {
    private RecurringTaskMapper() {}

    public static RecurringTask toEntity(RecurringTaskCreateRequest r) {
        if (r == null) return null;
        RecurringTask e = RecurringTask.builder()
                .title(r.getTitle())
                .projectId(r.getProjectId())
                .category(r.getCategory())
                .startDate(r.getStartDate())
                .dueDate(r.getDueDate())
                .noDueDate(r.getNoDueDate() != null && r.getNoDueDate())
                .statusId(r.getStatusId())
                .assignedEmployeeIds(r.getAssignedEmployeeIds())
                .description(r.getDescription())
                .milestoneId(r.getMilestoneId())
                .priority(r.getPriority() == null ? com.erp.project_service.entity.TaskPriority.MEDIUM : com.erp.project_service.entity.TaskPriority.valueOf(r.getPriority()))
                .isPrivate(r.getIsPrivate() != null && r.getIsPrivate())
                .repeatFlag(r.getRepeatFlag() != null && r.getRepeatFlag())
                .repeatEvery(r.getRepeatEvery())
                .repeatUnit(r.getRepeatUnit() == null ? null : com.erp.project_service.entity.RepeatUnit.valueOf(r.getRepeatUnit()))
                .cycle(r.getCycle())
                .build();
        return e;
    }

    public static RecurringTaskDto toDto(RecurringTask e) {
        if (e == null) return null;
        RecurringTaskDto d = new RecurringTaskDto();
        d.setId(e.getId());
        d.setTitle(e.getTitle());
        d.setProjectId(e.getProjectId());
        d.setCategory(e.getCategory());
        d.setStartDate(e.getStartDate());
        d.setDueDate(e.getDueDate());
        d.setNoDueDate(e.isNoDueDate());
        d.setStatusId(e.getStatusId());
        d.setAssignedEmployeeIds(e.getAssignedEmployeeIds());
        d.setDescription(e.getDescription());
        d.setMilestoneId(e.getMilestoneId());
        d.setPriority(e.getPriority() == null ? null : e.getPriority().name());
        d.setIsPrivate(e.isPrivate());
        d.setRepeatFlag(e.isRepeatFlag());
        d.setRepeatEvery(e.getRepeatEvery());
        d.setRepeatUnit(e.getRepeatUnit() == null ? null : e.getRepeatUnit().name());
        d.setCycle(e.getCycle());
        d.setRecurringStatus(e.getRecurringStatus() == null ? null : e.getRecurringStatus().name());
        d.setCreatedBy(e.getCreatedBy());
        d.setCreatedAt(e.getCreatedAt());
        return d;
    }
}
