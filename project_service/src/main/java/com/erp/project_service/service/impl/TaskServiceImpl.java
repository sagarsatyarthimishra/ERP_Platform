package com.erp.project_service.service.impl;

import com.erp.project_service.dto.task.TaskCreateRequest;
import com.erp.project_service.dto.task.TaskDto;
import com.erp.project_service.entity.Project;
import com.erp.project_service.entity.Task;
import com.erp.project_service.exception.BadRequestException;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.TaskMapper;
import com.erp.project_service.repository.ProjectRepository;
import com.erp.project_service.repository.TaskRepository;
import com.erp.project_service.security.SecurityUtils;
import com.erp.project_service.service.interfaces.TaskService;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final ProjectActivityService activityService;
    private final ProjectRepository projectRepository;

    @Override
    @Transactional
    public TaskDto create(Long projectId, TaskCreateRequest req, String createdBy) {
        // basic request sanity
        if (req == null) throw new BadRequestException("request body required");
        if (req.getProjectId() == null) throw new BadRequestException("projectId required in request");
        if (!projectId.equals(req.getProjectId())) throw new BadRequestException("projectId mismatch");

        // ensure project exists
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        // map incoming DTO -> entity
        Task t = TaskMapper.toEntity(req);
        t.setCreatedBy(createdBy);

        // ensure assignedEmployeeIds collection not null to avoid NPEs later
        if (t.getAssignedEmployeeIds() == null) {
            t.setAssignedEmployeeIds(new java.util.HashSet<>());
        }

        // determine initial status based on project rule and caller role
        boolean isAdmin = SecurityUtils.isAdmin();

        // If project requires admin approval for tasks and creator is not admin -> WAITING
        if (project.isTasksNeedAdminApproval() && !isAdmin) {
            t.setStatusEnum("WAITING");
        } else {
            // if the caller provided a status, keep it; otherwise set a sensible default for created tasks
            if (t.getStatusEnum() == null || t.getStatusEnum().isBlank()) {
                t.setStatusEnum("INCOMPLETE");
            }
        }

        // Additional validations (labels/milestone/dependent-task belonging to same project) can be enforced here.
        // e.g. if (t.getMilestoneId() != null) { verify milestone.projectId == projectId; }

        Task saved = taskRepository.save(t);
        activityService.record(projectId, createdBy, "TASK_CREATED", String.valueOf(saved.getId()));
        return TaskMapper.toDto(saved);
    }


    @Override
    public TaskDto get(Long projectId, Long taskId, String requesterId) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!t.getProjectId().equals(projectId)) throw new NotFoundException("Task not found in project");
        // enforce privacy: if private and requester isn't admin or assigned, forbid (TODO)
        return TaskMapper.toDto(t);
    }

    @Override
    @Transactional
    public TaskDto update(Long projectId, Long taskId, TaskCreateRequest req, String updatedBy) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!t.getProjectId().equals(projectId)) throw new BadRequestException("project mismatch");
        // apply changes (TODO: use mapper/merger)
        t.setTitle(req.getTitle() == null ? t.getTitle() : req.getTitle());
        Task saved = taskRepository.save(t);
        activityService.record(projectId, updatedBy, "TASK_UPDATED", String.valueOf(saved.getId()));
        return TaskMapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(Long projectId, Long taskId, String deletedBy) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!t.getProjectId().equals(projectId)) throw new NotFoundException("Task not found");
        taskRepository.deleteById(taskId);
        activityService.record(projectId, deletedBy, "TASK_DELETED", String.valueOf(taskId));
    }

    @Override
    public List<TaskDto> listByProject(Long projectId) {
        return taskRepository.findByProjectId(projectId).stream().map(TaskMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public List<TaskDto> listAssignedTo(String employeeId) {
        // pageable version preferred; returning all for now
        return taskRepository.findByAssignedEmployeeId(employeeId, org.springframework.data.domain.PageRequest.of(0, 1000))
                .stream().map(TaskMapper::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TaskDto changeStatus(Long projectId, Long taskId, Long statusId, String actor) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        t.setStatusId(statusId);
        Task saved = taskRepository.save(t);
        activityService.record(projectId, actor, "TASK_STATUS_CHANGED", statusId.toString());
        return TaskMapper.toDto(saved);
    }

    @Override
    @Transactional
    public TaskDto duplicate(Long projectId, Long taskId, String actor) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        Task copy = Task.builder()
                .title(t.getTitle() + " (copy)")
                .category(t.getCategory())
                .projectId(t.getProjectId())
                .startDate(t.getStartDate())
                .dueDate(t.getDueDate())
                .noDueDate(t.isNoDueDate())
                .statusId(t.getStatusId())
                .assignedEmployeeIds(t.getAssignedEmployeeIds())
                .description(t.getDescription())
                .milestoneId(t.getMilestoneId())
                .priority(t.getPriority())
                .isPrivate(t.isPrivate())
                .timeEstimateMinutes(t.getTimeEstimateMinutes())
                .isDependent(t.isDependent())
                .dependentTaskId(t.getDependentTaskId())
                .duplicateOfTaskId(t.getId())
                .createdBy(actor)
                .build();
        Task saved = taskRepository.save(copy);
        activityService.record(projectId, actor, "TASK_DUPLICATED", taskId + "->" + saved.getId());
        return TaskMapper.toDto(saved);
    }

    @Override
    @Transactional
    public TaskDto approveWaitingTask(Long projectId, Long taskId, String approver) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!"WAITING".equals(t.getStatusEnum())) throw new BadRequestException("Task not in waiting state");
        t.setStatusEnum("INCOMPLETE");
        Task saved = taskRepository.save(t);
        activityService.record(projectId, approver, "TASK_APPROVED", String.valueOf(taskId));
        return TaskMapper.toDto(saved);
    }
}
