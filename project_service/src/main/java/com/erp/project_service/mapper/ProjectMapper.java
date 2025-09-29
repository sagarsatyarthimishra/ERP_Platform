package com.erp.project_service.mapper;

import com.erp.project_service.dto.project.ProjectCreateRequest;
import com.erp.project_service.dto.project.ProjectDto;
import com.erp.project_service.dto.project.ProjectUpdateRequest;
import com.erp.project_service.entity.Project;

import java.util.HashSet;

public final class ProjectMapper {
    private ProjectMapper() {}

    public static Project toEntity(ProjectCreateRequest r) {
        if (r == null) return null;
        Project p = Project.builder()
                .shortCode(r.getShortCode())
                .name(r.getName())
                .startDate(r.getStartDate())
                .deadline(r.getDeadline())
                .noDeadline(r.getNoDeadline() != null && r.getNoDeadline())
                .category(r.getCategory())
                .departmentId(r.getDepartmentId())
                .clientId(r.getClientId())
                .summary(r.getSummary())
                .tasksNeedAdminApproval(r.getTasksNeedAdminApproval() != null && r.getTasksNeedAdminApproval())
                .currency(r.getCurrency())
                .budget(r.getBudget())
                .assignedEmployeeIds(r.getAssignedEmployeeIds() != null ?
                        r.getAssignedEmployeeIds() : new HashSet<>())
                .hoursEstimate(r.getHoursEstimate())
                .allowManualTimeLogs(r.getAllowManualTimeLogs() != null && r.getAllowManualTimeLogs())
                .build();
        return p;
    }

    public static ProjectDto toDto(Project e) {
        if (e == null) return null;
        return ProjectDto.builder()
                .id(e.getId())
                .shortCode(e.getShortCode())
                .name(e.getName())
                .startDate(e.getStartDate())
                .deadline(e.getDeadline())
                .noDeadline(e.isNoDeadline())
                .category(e.getCategory())
                .departmentId(e.getDepartmentId())
                .clientId(e.getClientId())
                .summary(e.getSummary())
                .tasksNeedAdminApproval(e.isTasksNeedAdminApproval())
                .currency(e.getCurrency())
                .budget(e.getBudget())
                .hoursEstimate(e.getHoursEstimate())
                .allowManualTimeLogs(e.isAllowManualTimeLogs())
                .addedBy(e.getAddedBy())
                .assignedEmployeeIds(e.getAssignedEmployeeIds())
                .projectStatus(e.getProjectStatus() == null ? null : e.getProjectStatus().name())
                .progressPercent(e.getProgressPercent())
                .calculateProgressThroughTasks(e.isCalculateProgressThroughTasks())
                .createdBy(e.getCreatedBy())
                .createdAt(e.getCreatedAt())
                .updatedBy(e.getUpdatedBy())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    // merge update request into existing entity (for service layer)
    public static void applyUpdate(ProjectUpdateRequest u, Project e) {
        if (u.getName() != null) e.setName(u.getName());
        if (u.getStartDate() != null) e.setStartDate(u.getStartDate());
        if (u.getNoDeadline() != null) e.setNoDeadline(u.getNoDeadline());
        if (u.getDeadline() != null) e.setDeadline(u.getDeadline());
        if (u.getCategory() != null) e.setCategory(u.getCategory());
        if (u.getDepartmentId() != null) e.setDepartmentId(u.getDepartmentId());
        if (u.getClientId() != null) e.setClientId(u.getClientId());
        if (u.getSummary() != null) e.setSummary(u.getSummary());
        if (u.getTasksNeedAdminApproval() != null) e.setTasksNeedAdminApproval(u.getTasksNeedAdminApproval());
        if (u.getCurrency() != null) e.setCurrency(u.getCurrency());
        if (u.getBudget() != null) e.setBudget(u.getBudget());
        if (u.getHoursEstimate() != null) e.setHoursEstimate(u.getHoursEstimate());
        if (u.getAllowManualTimeLogs() != null) e.setAllowManualTimeLogs(u.getAllowManualTimeLogs());
        if (u.getAssignedEmployeeIds() != null) {
            e.setAssignedEmployeeIds(u.getAssignedEmployeeIds());
        }
        if (u.getProjectStatus() != null) e.setProjectStatus(Enum.valueOf(com.erp.project_service.entity.ProjectStatus.class, u.getProjectStatus()));
        if (u.getProgressPercent() != null) e.setProgressPercent(u.getProgressPercent());
        if (u.getCalculateProgressThroughTasks() != null) e.setCalculateProgressThroughTasks(u.getCalculateProgressThroughTasks());
    }
}
