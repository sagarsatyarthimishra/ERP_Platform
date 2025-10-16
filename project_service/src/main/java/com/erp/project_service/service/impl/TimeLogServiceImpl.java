package com.erp.project_service.service.impl;

import com.erp.project_service.client.EmployeeClient;
import com.erp.project_service.dto.common.EmployeeMetaDto;
import com.erp.project_service.dto.timesheet.TimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.TimeLogDto;
import com.erp.project_service.entity.TimeLog;
import com.erp.project_service.exception.AccessDeniedException;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.TimeLogMapper;
import com.erp.project_service.repository.ProjectRepository;
import com.erp.project_service.repository.TaskRepository;
import com.erp.project_service.repository.TimeLogRepository;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.interfaces.TimeLogService;
import com.erp.project_service.service.notification.NotificationHelperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TimeLogServiceImpl implements TimeLogService {

    private final TimeLogRepository repo;
    private final ProjectActivityService activityService;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final EmployeeClient employeeClient; // NEW
    private final NotificationHelperService notificationHelper; // NEW


    @Override
    @Transactional
    public TimeLogDto create(TimeLogCreateRequest req, String actor) {
        // Authorization check: Employee can only create their own timelogs
        if (!hasAdminRole() && !actor.equals(req.getEmployeeId())) {
            throw new AccessDeniedException("You can only create your own timelogs");
        }

        // Validation: Check if employee belongs to task/project
        validateEmployeeAssignment(req.getEmployeeId(), req.getProjectId(), req.getTaskId());

        TimeLog t = TimeLogMapper.toEntity(req);
        t.setCreatedBy(actor);
        computeDuration(t);
        TimeLog saved = repo.save(t);

        // NEW: Send custom time log notification
        sendTimeLogNotification(actor, req.getEmployeeId(), req.getProjectId(), saved.getDurationMinutes(), "CREATED");

        activityService.record(t.getProjectId(), actor, "TIMELOG_CREATED", String.valueOf(saved.getId()));

        // Convert to DTO with employee details
        return toDtoWithEmployeeDetails(saved);
    }

    @Override
    @Transactional
    public TimeLogDto update(Long id, TimeLogCreateRequest req, String actor) {
        TimeLog t = repo.findById(id).orElseThrow(() -> new NotFoundException("TimeLog not found"));

        // Authorization check: Employee can only update their own timelogs
        if (!hasAdminRole() && !actor.equals(t.getEmployeeId())) {
            throw new AccessDeniedException("You can only update your own timelogs");
        }

        // Determine which employeeId to validate
        String employeeIdToValidate;
        if (hasAdminRole() && req.getEmployeeId() != null) {
            // Admin is changing employeeId, validate the NEW employee
            employeeIdToValidate = req.getEmployeeId();
        } else {
            // Employee updating their own OR admin not changing employeeId
            employeeIdToValidate = t.getEmployeeId();
        }

        // Validation: Check if employee belongs to task/project
        validateEmployeeAssignment(employeeIdToValidate, req.getProjectId(), req.getTaskId());

        // Apply updates
        if (req.getProjectId() != null) t.setProjectId(req.getProjectId());
        if (req.getTaskId() != null) t.setTaskId(req.getTaskId());
        if (req.getStartDate() != null) t.setStartDate(req.getStartDate());
        if (req.getStartTime() != null) t.setStartTime(req.getStartTime());
        if (req.getEndDate() != null) t.setEndDate(req.getEndDate());
        if (req.getEndTime() != null) t.setEndTime(req.getEndTime());
        if (req.getMemo() != null) t.setMemo(req.getMemo());

        // If admin is updating someone else's timelog, allow employeeId change
        if (hasAdminRole() && req.getEmployeeId() != null && !req.getEmployeeId().equals(t.getEmployeeId())) {
            t.setEmployeeId(req.getEmployeeId());
        }

        t.setUpdatedBy(actor);
        computeDuration(t);
        TimeLog saved = repo.save(t);

        // NEW: Send time log update notification
        sendTimeLogNotification(actor, t.getEmployeeId(), t.getProjectId(), saved.getDurationMinutes(), "UPDATED");

        activityService.record(t.getProjectId(), actor, "TIMELOG_UPDATED", String.valueOf(saved.getId()));

        // Convert to DTO with employee details
        return toDtoWithEmployeeDetails(saved);
    }

    @Override
    @Transactional
    public void delete(Long id, String actor) {
        TimeLog t = repo.findById(id).orElseThrow(() -> new NotFoundException("TimeLog not found"));

        // Authorization check: Employee can only delete their own timelogs
        if (!hasAdminRole() && !actor.equals(t.getEmployeeId())) {
            throw new AccessDeniedException("You can only delete your own timelogs");
        }

        repo.deleteById(id);

        // NEW: Send time log deletion notification
        sendTimeLogNotification(actor, t.getEmployeeId(), t.getProjectId(), t.getDurationMinutes(), "DELETED");

        activityService.record(t.getProjectId(), actor, "TIMELOG_DELETED", String.valueOf(id));
    }


    //Notifiction helper
    // NEW METHOD: Send time log notification
    private void sendTimeLogNotification(String actor, String employeeId, Long projectId, Long durationMinutes, String action) {
        try {
            String title = "";
            String message = "";
            Long durationHours = durationMinutes != null ? durationMinutes / 60 : 0;

            if ("CREATED".equals(action)) {
                title = "⏱️ Time Log Created";
                message = String.format(
                        "Time log has been successfully created. " +
                                "Project ID: %d | Duration: %d hours (%d minutes). " +
                                "The entry has been recorded in your timesheet.",
                        projectId, durationHours, durationMinutes
                );
            } else if ("UPDATED".equals(action)) {
                title = "✏️ Time Log Updated";
                message = String.format(
                        "Your time log has been updated. " +
                                "Project ID: %d | Duration: %d hours (%d minutes). " +
                                "Changes have been saved successfully.",
                        projectId, durationHours, durationMinutes
                );
            } else if ("DELETED".equals(action)) {
                title = "🗑️ Time Log Deleted";
                message = String.format(
                        "Time log has been deleted. " +
                                "Project ID: %d | Duration: %d hours (%d minutes). " +
                                "The entry has been removed from your timesheet.",
                        projectId, durationHours, durationMinutes
                );
            }

            notificationHelper.sendNotification(actor, employeeId, title, message, "TIME_LOG");

            log.info("Time log {} notification sent to {}", action, employeeId);

        } catch (Exception e) {
            log.error("Failed to send time log {} notification: {}", action, e.getMessage());
        }
    }



    @Override
    public List<TimeLogDto> listByEmployee(String employeeId) {
        // Authorization check: Employee can only view their own timelogs
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!hasAdminRole() && !currentUser.equals(employeeId)) {
            throw new AccessDeniedException("You can only view your own timelogs");
        }

        List<TimeLog> timeLogs = repo.findByEmployeeId(employeeId);
        return toDtoListWithEmployeeDetails(timeLogs);
    }

    @Override
    public List<TimeLogDto> listAll() {
        List<TimeLog> timeLogs = repo.findAll();
        return toDtoListWithEmployeeDetails(timeLogs);
    }

    @Override
    public List<TimeLogDto> listByProject(Long projectId, String actor) {
        // Validate project exists and user has access
        validateUserProjectAccess(actor, projectId);

        // Get all time logs for the project
        List<TimeLog> timeLogs = repo.findByProjectId(projectId);

        // Convert to DTOs with employee details
        return toDtoListWithEmployeeDetails(timeLogs);
    }

    // NEW METHOD: Validate user has access to project
    private void validateUserProjectAccess(String userId, Long projectId) {
        if (projectId == null) {
            throw new AccessDeniedException("Project ID is required");
        }

        // Check if user is admin
        if (hasAdminRole()) {
            return; // Admin has access to all projects
        }

        // Check if user is assigned to the project
        boolean isAssignedToProject = projectRepository.isEmployeeAssignedToProject(projectId, userId);
        if (!isAssignedToProject) {
            throw new AccessDeniedException("You are not assigned to project " + projectId);
        }
    }

    @Override
    public Long sumDurationMinutesByProject(Long projectId) {
        Long s = repo.sumDurationMinutesByProjectId(projectId);
        return s == null ? 0L : s;
    }

    // NEW METHOD: Convert single TimeLog to DTO with employee details
    private TimeLogDto toDtoWithEmployeeDetails(TimeLog timeLog) {
        TimeLogDto dto = TimeLogMapper.toDto(timeLog);

        // Fetch employee details
        try {
            EmployeeMetaDto employeeDetail = employeeClient.getMeta(timeLog.getEmployeeId());
            if (employeeDetail != null) {
                dto.setEmployees(List.of(employeeDetail));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee details for ID: {}", timeLog.getEmployeeId(), e);
            // Continue without employee details
        }

        return dto;
    }

    // NEW METHOD: Convert list of TimeLogs to DTOs with employee details
    private List<TimeLogDto> toDtoListWithEmployeeDetails(List<TimeLog> timeLogs) {
        if (timeLogs == null || timeLogs.isEmpty()) {
            return Collections.emptyList();
        }

        // Extract unique employee IDs
        Set<String> employeeIds = timeLogs.stream()
                .map(TimeLog::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // Fetch employee details and create a map
        Map<String, EmployeeMetaDto> employeeMap = fetchEmployeeDetailsMap(employeeIds);

        // Convert to DTOs
        return timeLogs.stream().map(timeLog -> {
            TimeLogDto dto = TimeLogMapper.toDto(timeLog);

            // Set employee details
            EmployeeMetaDto employeeDetail = employeeMap.get(timeLog.getEmployeeId());
            if (employeeDetail != null) {
                dto.setEmployees(List.of(employeeDetail));
            }

            return dto;
        }).collect(Collectors.toList());
    }

    // NEW METHOD: Fetch employee details and return as Map
    private Map<String, EmployeeMetaDto> fetchEmployeeDetailsMap(Set<String> employeeIds) {
        Map<String, EmployeeMetaDto> employeeMap = new HashMap<>();

        if (employeeIds == null || employeeIds.isEmpty()) {
            return employeeMap;
        }

        // Fetch each employee detail individually
        for (String employeeId : employeeIds) {
            try {
                EmployeeMetaDto employeeDetail = employeeClient.getMeta(employeeId);
                if (employeeDetail != null) {
                    employeeMap.put(employeeId, employeeDetail);
                }
            } catch (Exception e) {
                log.warn("Failed to fetch employee details for ID: {}", employeeId, e);
                // Continue with other employees
            }
        }

        return employeeMap;
    }

    private void validateEmployeeAssignment(String employeeId, Long projectId, Long taskId) {
        // If taskId is provided, check task assignment
        if (taskId != null) {
            boolean isAssignedToTask = taskRepository.isEmployeeAssignedToTask(employeeId, taskId);
            if (!isAssignedToTask) {
                throw new AccessDeniedException("Employee " + employeeId + " is not assigned to task " + taskId);
            }
        }

        // If projectId is provided, check project assignment
        if (projectId != null) {
            boolean isAssignedToProject = projectRepository.isEmployeeAssignedToProject(projectId, employeeId);
            if (!isAssignedToProject) {
                throw new AccessDeniedException("Employee " + employeeId + " is not assigned to project " + projectId);
            }
        }

        // If both are null, it's okay (general timelog without specific project/task)
    }

//    private void computeDuration(TimeLog t) {
//        if (t.getStartDate() != null && t.getEndDate() != null && t.getStartTime() != null && t.getEndTime() != null) {
//            try {
//                LocalDate sd = t.getStartDate();
//                LocalDate ed = t.getEndDate();
//                LocalTime st = t.getStartTime();
//                LocalTime et = t.getEndTime();
//                long minutes = Duration.between(sd.atTime(st), ed.atTime(et)).toHours();
//                t.setDurationMinutes(Math.max(0L, minutes));
//            } catch (Exception ex) {
//                t.setDurationMinutes(0L);
//            }
//        } else {
//            t.setDurationMinutes(0L);
//        }
//    }

    private void computeDuration(TimeLog t) {
        if (t.getStartDate() != null && t.getEndDate() != null && t.getStartTime() != null && t.getEndTime() != null) {
            try {
                LocalDateTime startDateTime = LocalDateTime.of(t.getStartDate(), t.getStartTime());
                LocalDateTime endDateTime = LocalDateTime.of(t.getEndDate(), t.getEndTime());

                long minutes = Duration.between(startDateTime, endDateTime).toMinutes();
                t.setDurationMinutes(Math.max(0L, minutes));

            } catch (Exception ex) {
                log.error("Error computing duration for timelog: {}", t.getId(), ex);
                t.setDurationMinutes(0L);
            }
        } else {
            t.setDurationMinutes(0L);
        }
    }

    // Helper method to check if current user has admin role
    private boolean hasAdminRole() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN"));
    }
}