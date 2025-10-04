package com.erp.project_service.service.impl;

import com.erp.project_service.client.EmployeeClient;
import com.erp.project_service.dto.common.EmployeeMetaDto;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogDto;
import com.erp.project_service.entity.WeeklyTimeLog;
import com.erp.project_service.exception.AccessDeniedException;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.WeeklyTimeLogMapper;
import com.erp.project_service.repository.TaskRepository;
import com.erp.project_service.repository.WeeklyTimeLogRepository;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.interfaces.WeeklyTimeLogService;
import com.erp.project_service.service.notification.NotificationHelperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeeklyTimeLogServiceImpl implements WeeklyTimeLogService {

    private final WeeklyTimeLogRepository repo;
    private final TaskRepository taskRepository;
    private final ProjectActivityService activityService;
    private final EmployeeClient employeeClient;
    private final NotificationHelperService notificationHelper; // NEW

    @Override
    @Transactional
    public WeeklyTimeLogDto createOrUpdateWeekly(WeeklyTimeLogCreateRequest req, String actor) {
        // Set employeeId to current user (actor) - everyone creates their own
        req.setEmployeeId(actor);

        // Validation: Check if employee is assigned to the task
        if (req.getTaskId() != null) {
            boolean isAssignedToTask = taskRepository.isEmployeeAssignedToTask(actor, req.getTaskId());
            if (!isAssignedToTask) {
                throw new AccessDeniedException("You are not assigned to task " + req.getTaskId());
            }
        }

        LocalDate weekStart = req.getWeekStartDate();
        WeeklyTimeLog existing = repo.findByEmployeeIdAndWeekStartDate(actor, weekStart).orElse(null);
        WeeklyTimeLog entity = WeeklyTimeLogMapper.toEntity(req);
        entity.setUpdatedBy(actor);

        // Format week range for notification
        String weekRange = formatWeekRange(weekStart);
        Integer totalHours = calculateTotalHours(req);

        if (existing == null) {
            entity.setCreatedBy(actor);
            WeeklyTimeLog saved = repo.save(entity);

            // Get projectId from task for activity recording
            Long projectId = getProjectIdFromTask(req.getTaskId());
            activityService.record(projectId, actor, "WEEKLY_TIMELOG_CREATED", String.valueOf(saved.getId()));

            // NEW: Send notification for weekly timesheet creation
            sendWeeklyTimesheetNotification(actor, weekRange, totalHours, "CREATED");

            return toDtoWithEmployeeDetails(saved);
        } else {
            // update fields
            existing.setTaskId(entity.getTaskId());
            existing.setDay1Hours(entity.getDay1Hours());
            existing.setDay2Hours(entity.getDay2Hours());
            existing.setDay3Hours(entity.getDay3Hours());
            existing.setDay4Hours(entity.getDay4Hours());
            existing.setDay5Hours(entity.getDay5Hours());
            existing.setDay6Hours(entity.getDay6Hours());
            existing.setDay7Hours(entity.getDay7Hours());
            existing.setTotalHours(entity.getTotalHours());
            existing.setUpdatedBy(actor);
            WeeklyTimeLog saved = repo.save(existing);

            // Get projectId from task for activity recording
            Long projectId = getProjectIdFromTask(existing.getTaskId());
            activityService.record(projectId, actor, "WEEKLY_TIMELOG_UPDATED", String.valueOf(saved.getId()));

            // NEW: Send notification for weekly timesheet update
            sendWeeklyTimesheetNotification(actor, weekRange, totalHours, "UPDATED");

            return toDtoWithEmployeeDetails(saved);
        }
    }

    @Override
    public WeeklyTimeLogDto getByEmployeeAndWeek(String employeeId, LocalDate weekStartDate) {
        // Authorization check: Everyone can only view their own weekly logs
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!currentUser.equals(employeeId)) {
            throw new AccessDeniedException("You can only view your own weekly timesheets");
        }

        WeeklyTimeLog w = repo.findByEmployeeIdAndWeekStartDate(employeeId, weekStartDate)
                .orElseThrow(() -> new NotFoundException("Weekly log not found"));
        return toDtoWithEmployeeDetails(w);
    }

    @Override
    public List<WeeklyTimeLogDto> getByEmployeeAndWeekAll(String employeeId) {
        // Authorization check: Everyone can only view their own weekly logs
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!currentUser.equals(employeeId)) {
            throw new AccessDeniedException("You can only view your own weekly timesheets");
        }

        // Get all weekly logs for the employee
        List<WeeklyTimeLog> weeklyLogs = repo.findByEmployeeId(employeeId);

        if (weeklyLogs.isEmpty()) {
            throw new NotFoundException("No weekly logs found for employee: " + employeeId);
        }

        // Convert to DTO list with employee details
        return toDtoListWithEmployeeDetail(weeklyLogs);
    }

    // NEW METHOD: Send weekly timesheet notification
    private void sendWeeklyTimesheetNotification(String employeeId, String weekRange, Integer totalHours, String action) {
        try {
            String title = "";
            String message = "";

            if ("CREATED".equals(action)) {
                title = "📅 Weekly Timesheet Submitted";
                message = String.format(
                        "Your weekly timesheet for %s has been successfully submitted. " +
                                "Total hours logged: %d hours. The timesheet is now pending review.",
                        weekRange, totalHours
                );
            } else if ("UPDATED".equals(action)) {
                title = "📝 Weekly Timesheet Updated";
                message = String.format(
                        "Your weekly timesheet for %s has been updated. " +
                                "Total hours logged: %d hours. Changes have been saved successfully.",
                        weekRange, totalHours
                );
            }

            // Send notification to the employee
            notificationHelper.sendNotification("system", employeeId, title, message, "WEEKLY_TIMESHEET");

            log.info("Weekly timesheet notification sent to {} for {}", employeeId, weekRange);

        } catch (Exception e) {
            log.error("Failed to send weekly timesheet notification to {}: {}", employeeId, e.getMessage());
            // Don't throw exception - notification failure shouldn't break main operation
        }
    }

    // NEW METHOD: Format week range for display (e.g., "Jan 15 - Jan 21, 2024")
    private String formatWeekRange(LocalDate weekStart) {
        try {
            LocalDate weekEnd = weekStart.plusDays(6);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd");

            if (weekStart.getYear() == weekEnd.getYear()) {
                return String.format("%s - %s, %d",
                        weekStart.format(formatter),
                        weekEnd.format(formatter),
                        weekStart.getYear());
            } else {
                return String.format("%s, %d - %s, %d",
                        weekStart.format(formatter), weekStart.getYear(),
                        weekEnd.format(formatter), weekEnd.getYear());
            }
        } catch (Exception e) {
            log.warn("Failed to format week range: {}", e.getMessage());
            return weekStart.toString();
        }
    }

    // NEW METHOD: Calculate total hours from request
    private Integer calculateTotalHours(WeeklyTimeLogCreateRequest req) {
        return (req.getDay1Hours() == null ? 0 : req.getDay1Hours()) +
                (req.getDay2Hours() == null ? 0 : req.getDay2Hours()) +
                (req.getDay3Hours() == null ? 0 : req.getDay3Hours()) +
                (req.getDay4Hours() == null ? 0 : req.getDay4Hours()) +
                (req.getDay5Hours() == null ? 0 : req.getDay5Hours()) +
                (req.getDay6Hours() == null ? 0 : req.getDay6Hours()) +
                (req.getDay7Hours() == null ? 0 : req.getDay7Hours());
    }

    // NEW METHOD: Convert list of WeeklyTimeLog to list of DTOs with employee details
    private List<WeeklyTimeLogDto> toDtoListWithEmployeeDetail(List<WeeklyTimeLog> weeklyLogs) {
        if (weeklyLogs == null || weeklyLogs.isEmpty()) {
            return List.of();
        }

        // Get employee details once for all logs
        EmployeeMetaDto employeeDetail = null;
        try {
            employeeDetail = employeeClient.getMeta(weeklyLogs.get(0).getEmployeeId());
        } catch (Exception e) {
            log.warn("Failed to fetch employee details for ID: {}", weeklyLogs.get(0).getEmployeeId(), e);
        }

        final EmployeeMetaDto finalEmployeeDetail = employeeDetail;

        // Convert each entity to DTO
        return weeklyLogs.stream()
                .map(weeklyLog -> {
                    WeeklyTimeLogDto dto = WeeklyTimeLogMapper.toDto(weeklyLog);
                    if (finalEmployeeDetail != null) {
                        dto.setEmployees(List.of(finalEmployeeDetail));
                    }
                    return dto;
                })
                .collect(Collectors.toList());
    }

    // NEW METHOD: Convert to DTO with employee details
    private WeeklyTimeLogDto toDtoWithEmployeeDetails(WeeklyTimeLog weeklyTimeLog) {
        WeeklyTimeLogDto dto = WeeklyTimeLogMapper.toDto(weeklyTimeLog);

        // Fetch employee details
        try {
            EmployeeMetaDto employeeDetail = employeeClient.getMeta(weeklyTimeLog.getEmployeeId());
            if (employeeDetail != null) {
                dto.setEmployees(List.of(employeeDetail));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee details for ID: {}", weeklyTimeLog.getEmployeeId(), e);
            // Continue without employee details
        }

        return dto;
    }

    // NEW METHOD: Get projectId from task (for activity recording)
    private Long getProjectIdFromTask(Long taskId) {
        if (taskId == null) {
            return null;
        }
        try {
            return taskRepository.findById(taskId)
                    .map(task -> task.getProjectId())
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Failed to get projectId for task: {}", taskId, e);
            return null;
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