package com.erp.project_service.service.impl;

import com.erp.project_service.client.EmployeeClient;
import com.erp.project_service.dto.common.EmployeeMetaDto;
import com.erp.project_service.dto.file.FileMetaDto;
import com.erp.project_service.dto.milestone.MilestoneDto;
import com.erp.project_service.dto.task.EmployeeTaskCreateRequest;
import com.erp.project_service.dto.task.LabelDto;
import com.erp.project_service.dto.task.TaskCreateRequest;
import com.erp.project_service.dto.task.TaskDto;
import com.erp.project_service.entity.*;
import com.erp.project_service.exception.BadRequestException;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.TaskMapper;
import com.erp.project_service.repository.*;
import com.erp.project_service.security.SecurityUtils;
import com.erp.project_service.service.interfaces.FileService;
import com.erp.project_service.service.interfaces.SubtaskService;
import com.erp.project_service.service.interfaces.TaskService;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final ProjectActivityService activityService;
    private final ProjectRepository projectRepository;
    private final FileService fileService;
    private final FileMetaRepository fileMetaRepository;
    private final EmployeeClient employeeClient;
    private final LabelRepository labelRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final TaskCategoryRepository taskCategoryRepository;
    private final TaskStageRepository taskStageRepository;
    private final SubtaskService subtaskService; // ✅ ADD this dependency
    private final SubtaskRepository subtaskRepository; // ✅ ADD this dependency



/*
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

        // Fetch and set complete category if provided
        if (req.getCategoryId() != null && req.getCategoryId().getId() != null) {
            TaskCategory category = taskCategoryRepository.findById(req.getCategoryId().getId())
                    .orElseThrow(() -> new BadRequestException("Category not found: " + req.getCategoryId().getId()));
            t.setCategoryId(category);
        }

        // Handle TaskStage from taskStageId
        // ✅ FIX: Handle TaskStage from taskStageId - MOVE THIS LOGIC LOWER
        TaskStage requestedTaskStage = null;
        if (req.getTaskStageId() != null) {
            requestedTaskStage = taskStageRepository.findById(req.getTaskStageId())
                    .orElseThrow(() -> new BadRequestException("TaskStage not found: " + req.getTaskStageId()));
        }

        // ensure assignedEmployeeIds collection not null to avoid NPEs later
        if (t.getAssignedEmployeeIds() == null) {
            t.setAssignedEmployeeIds(new HashSet<>());
        }

        // determine initial status based on project rule and caller role
        boolean isAdmin = SecurityUtils.isAdmin();

        // If project requires admin approval for tasks and creator is not admin -> WAITING
        if (project.isTasksNeedAdminApproval() && !isAdmin) {
            t.setStatusEnum("WAITING");
            // Also try to set WAITING TaskStage
            try {
                TaskStage waitingStage = taskStageRepository.findByName("WAITING")
                        .orElse(null);
                if (waitingStage != null) {
                    t.setTaskStage(waitingStage);
                }
            } catch (Exception e) {
                log.warn("Failed to set WAITING task stage: {}", e.getMessage());
            }
        } else {
            // ✅ FIX: Use the requested TaskStage if provided, otherwise set default
            if (requestedTaskStage != null) {
                t.setTaskStage(requestedTaskStage);
                // Also set statusEnum based on TaskStage name
                if (requestedTaskStage.getName() != null) {
                    t.setStatusEnum(requestedTaskStage.getName());
                }
            } else {
                // if no task stage is provided, set default one
                if (t.getStatusEnum() == null || t.getStatusEnum().isBlank()) {
                    t.setStatusEnum("INCOMPLETE");
                }
                // Set default TaskStage if not already set
                if (t.getTaskStage() == null) {
                    try {
                        TaskStage defaultStage = taskStageRepository.findFirstByOrderByIdAsc()
                                .orElse(null);
                        if (defaultStage != null) {
                            t.setTaskStage(defaultStage);
                        }
                    } catch (Exception e) {
                        log.warn("Failed to set default task stage: {}", e.getMessage());
                    }
                }
            }
        }
        // ----- Additional validations -----

        // 1) Milestone belongs to same project (if provided)
        if (t.getMilestoneId() != null) {
            ProjectMilestone milestone = milestoneRepository.findById(t.getMilestoneId())
                    .orElseThrow(() -> new BadRequestException("Milestone not found: " + t.getMilestoneId()));
            if (!projectId.equals(milestone.getProjectId())) {
                throw new BadRequestException("Milestone does not belong to project");
            }
        }

        // Set labels if provided in request
        if (req.getLabelIds() != null && !req.getLabelIds().isEmpty()) {
            try {
                // Fetch labels from database
                List<Label> labels = labelRepository.findAllById(req.getLabelIds());

                // Verify all labels belong to the same project
                List<Label> validLabels = labels.stream()
                        .filter(label -> label.getProjectId() != null && label.getProjectId().equals(projectId))
                        .collect(Collectors.toList());

                // Set labels to task
                t.setLabels(new HashSet<>(validLabels));

                log.info("Set {} labels for task {}", validLabels.size(), t.getId());
            } catch (Exception e) {
                log.warn("Failed to set labels for task: {}", e.getMessage());
            }
        }

        // 3) Dependent task: must exist and belong to same project and not be the same task
        if (t.isDependent() && t.getDependentTaskId() != null) {
            if (t.getDependentTaskId().equals(t.getId())) {
                throw new BadRequestException("Task cannot depend on itself");
            }
            Task dependent = taskRepository.findById(t.getDependentTaskId())
                    .orElseThrow(() -> new BadRequestException("Dependent task not found: " + t.getDependentTaskId()));
            if (!projectId.equals(dependent.getProjectId())) {
                throw new BadRequestException("Dependent task does not belong to same project");
            }
        }

        // Check if assigned employees are actually assigned to the project
        if (t.getAssignedEmployeeIds() != null && !t.getAssignedEmployeeIds().isEmpty()) {
            List<String> notAssignedToProject = new ArrayList<>();
            List<String> validEmployees = new ArrayList<>();

            for (String empId : t.getAssignedEmployeeIds()) {
                // Check if employee exists and is assigned to project
                if (project.getAssignedEmployeeIds() != null && project.getAssignedEmployeeIds().contains(empId)) {
                    validEmployees.add(empId);
                } else {
                    notAssignedToProject.add(empId);
                }
            }

            // Only assign employees who are actually assigned to project
            t.setAssignedEmployeeIds(new HashSet<>(validEmployees));

            // Log warning for employees not assigned to project
            if (!notAssignedToProject.isEmpty()) {
                log.warn("Employees {} are not assigned to project {}. They were not assigned to the task.",
                        notAssignedToProject, projectId);
            }
        }

        // 5) Time estimate
        if (req.getTimeEstimateMinutes() != null) {
            t.setTimeEstimateMinutes(req.getTimeEstimateMinutes());
        }

        // Persist task
        Task saved = taskRepository.save(t);

        // Handle file upload if present
        if (req.getTaskFile() != null && !req.getTaskFile().isEmpty()) {
            try {
                uploadFileInNewTransaction(saved.getId(), req.getTaskFile(), createdBy);
            } catch (Exception e) {
                log.error("Failed to upload task file for task: " + saved.getId() + ", but task was created successfully", e);
            }
        }

        // Record activity
        activityService.record(projectId, createdBy, "TASK_CREATED", String.valueOf(saved.getId()));

        // Return enriched TaskDto
        return enrichTaskDto(saved);
    }

 */


    @Override
    @Transactional
    public TaskDto create(Long projectId, TaskCreateRequest req, String createdBy) {
        if (req == null) throw new BadRequestException("request body required");
        if (req.getProjectId() == null) throw new BadRequestException("projectId required in request");
        if (!projectId.equals(req.getProjectId())) throw new BadRequestException("projectId mismatch");

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        Task t = TaskMapper.toEntity(req);
        t.setCreatedBy(createdBy);

        // Category handling (if provided)
        if (req.getCategoryId() != null && req.getCategoryId().getId() != null) {
            TaskCategory category = taskCategoryRepository.findById(req.getCategoryId().getId())
                    .orElseThrow(() -> new BadRequestException("Category not found: " + req.getCategoryId().getId()));
            t.setCategoryId(category);
        }

        if (t.getAssignedEmployeeIds() == null) t.setAssignedEmployeeIds(new HashSet<>());

        boolean isAdmin = SecurityUtils.isAdmin();

        // NEW RULES (as requested):
        // - If project requires admin approval (project.isTasksNeedAdminApproval() == true)
        //   -> Employee-created tasks MUST be set to WAITING (and approvedByAdmin=false), even if they pass taskStageId.
        // - Admin-created tasks allowed to set any stage/status and will be marked approved (approvedByAdmin = true).
        // - If project does NOT require admin approval, employee-created tasks honor provided stage and are marked approved.

        TaskStage requestedTaskStage = null;
        if (req.getTaskStageId() != null) {
            requestedTaskStage = taskStageRepository.findById(req.getTaskStageId())
                    .orElseThrow(() -> new BadRequestException("TaskStage not found: " + req.getTaskStageId()));
        }

        if (isAdmin) {
            // Admin-created -> full freedom
            if (requestedTaskStage != null) {
                t.setTaskStage(requestedTaskStage);
                if (requestedTaskStage.getName() != null && !requestedTaskStage.getName().isBlank()) {
                    t.setStatusEnum(requestedTaskStage.getName());
                }
            } else {
                if (t.getStatusEnum() == null || t.getStatusEnum().isBlank()) {
                    t.setStatusEnum("INCOMPLETE");
                }
                if (t.getTaskStage() == null) {
                    TaskStage defaultStage = taskStageRepository.findFirstByOrderByIdAsc().orElse(null);
                    if (defaultStage != null) t.setTaskStage(defaultStage);
                }
            }
            t.setApprovedByAdmin(true);
            t.setApprovedAt(java.time.Instant.now());
            t.setApprovedBy(createdBy);

        } else {
            // Creator is employee
            if (project.isTasksNeedAdminApproval()) {
                // Force WAITING state regardless of provided taskStageId
                t.setStatusEnum("WAITING");
                TaskStage waitingStage = taskStageRepository.findByName("WAITING").orElse(null);
                if (waitingStage != null) t.setTaskStage(waitingStage);
                t.setApprovedByAdmin(false);
            } else {
                // Project doesn't require admin approval -> honor employee-provided stage (if any)
                if (requestedTaskStage != null) {
                    t.setTaskStage(requestedTaskStage);
                    if (requestedTaskStage.getName() != null && !requestedTaskStage.getName().isBlank()) {
                        t.setStatusEnum(requestedTaskStage.getName());
                    }
                } else {
                    if (t.getStatusEnum() == null || t.getStatusEnum().isBlank()) {
                        t.setStatusEnum("INCOMPLETE");
                    }
                    if (t.getTaskStage() == null) {
                        TaskStage defaultStage = taskStageRepository.findFirstByOrderByIdAsc().orElse(null);
                        if (defaultStage != null) t.setTaskStage(defaultStage);
                    }
                }
                // Mark as implicitly approved since project doesn't require admin approval
                t.setApprovedByAdmin(true);
                t.setApprovedAt(java.time.Instant.now());
                t.setApprovedBy(createdBy);
            }
        }

        // ----- Additional validations -----
        if (t.getMilestoneId() != null) {
            ProjectMilestone milestone = milestoneRepository.findById(t.getMilestoneId())
                    .orElseThrow(() -> new BadRequestException("Milestone not found: " + t.getMilestoneId()));
            if (!projectId.equals(milestone.getProjectId())) {
                throw new BadRequestException("Milestone does not belong to project");
            }
        }

        if (req.getLabelIds() != null && !req.getLabelIds().isEmpty()) {
            List<Label> labels = labelRepository.findAllById(req.getLabelIds());
            List<Label> validLabels = labels.stream()
                    .filter(label -> label.getProjectId() != null && label.getProjectId().equals(projectId))
                    .collect(Collectors.toList());
            t.setLabels(new HashSet<>(validLabels));
        }

        if (Boolean.TRUE.equals(t.isDependent()) && t.getDependentTaskId() != null) {
            if (t.getDependentTaskId().equals(t.getId())) throw new BadRequestException("Task cannot depend on itself");
            Task dependent = taskRepository.findById(t.getDependentTaskId())
                    .orElseThrow(() -> new BadRequestException("Dependent task not found: " + t.getDependentTaskId()));
            if (!projectId.equals(dependent.getProjectId())) {
                throw new BadRequestException("Dependent task does not belong to same project");
            }
        }

        // only keep employees assigned to project
        if (t.getAssignedEmployeeIds() != null && !t.getAssignedEmployeeIds().isEmpty()) {
            List<String> notAssignedToProject = new ArrayList<>();
            List<String> validEmployees = new ArrayList<>();
            for (String empId : t.getAssignedEmployeeIds()) {
                if (project.getAssignedEmployeeIds() != null && project.getAssignedEmployeeIds().contains(empId)) {
                    validEmployees.add(empId);
                } else {
                    notAssignedToProject.add(empId);
                }
            }
            t.setAssignedEmployeeIds(new HashSet<>(validEmployees));
            if (!notAssignedToProject.isEmpty()) {
                log.warn("Employees {} are not assigned to project {}. They were not assigned to the task.",
                        notAssignedToProject, projectId);
            }
        }

        if (req.getTimeEstimateMinutes() != null) {
            t.setTimeEstimateMinutes(req.getTimeEstimateMinutes());
        }

        // Persist
        Task saved = taskRepository.save(t);

        // File upload non-fatal
        if (req.getTaskFile() != null && !req.getTaskFile().isEmpty()) {
            try {
                uploadFileInNewTransaction(saved.getId(), req.getTaskFile(), createdBy);
            } catch (Exception e) {
                log.error("Failed to upload task file for task: " + saved.getId(), e);
            }
        }

        activityService.record(projectId, createdBy, "TASK_CREATED", String.valueOf(saved.getId()));

        return enrichTaskDto(saved);
    }

    @Override
    @Transactional
    public TaskDto creates(Long projectId, EmployeeTaskCreateRequest req, String createdBy) {
        if (req == null) throw new BadRequestException("request body required");
        if (req.getProjectId() == null) throw new BadRequestException("projectId required in request");
        if (!projectId.equals(req.getProjectId())) throw new BadRequestException("projectId mismatch");

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        Task t = TaskMapper.toEntitys(req);
        t.setCreatedBy(createdBy);

        // Category handling (if provided)
        if (req.getCategoryId() != null && req.getCategoryId().getId() != null) {
            TaskCategory category = taskCategoryRepository.findById(req.getCategoryId().getId())
                    .orElseThrow(() -> new BadRequestException("Category not found: " + req.getCategoryId().getId()));
            t.setCategoryId(category);
        }

        if (t.getAssignedEmployeeIds() == null) t.setAssignedEmployeeIds(new HashSet<>());

        boolean isAdmin = SecurityUtils.isAdmin();

        // NEW RULES (as requested):
        // - If project requires admin approval (project.isTasksNeedAdminApproval() == true)
        //   -> Employee-created tasks MUST be set to WAITING (and approvedByAdmin=false), even if they pass taskStageId.
        // - Admin-created tasks allowed to set any stage/status and will be marked approved (approvedByAdmin = true).
        // - If project does NOT require admin approval, employee-created tasks honor provided stage and are marked approved.

        TaskStage requestedTaskStage = null;
        if (req.getTaskStageId() != null) {
            requestedTaskStage = taskStageRepository.findById(req.getTaskStageId())
                    .orElseThrow(() -> new BadRequestException("TaskStage not found: " + req.getTaskStageId()));
        }

        if (isAdmin) {
            // Admin-created -> full freedom
            if (requestedTaskStage != null) {
                t.setTaskStage(requestedTaskStage);
                if (requestedTaskStage.getName() != null && !requestedTaskStage.getName().isBlank()) {
                    t.setStatusEnum(requestedTaskStage.getName());
                }
            } else {
                if (t.getStatusEnum() == null || t.getStatusEnum().isBlank()) {
                    t.setStatusEnum("Incomplete");
                }
                if (t.getTaskStage() == null) {
                    TaskStage defaultStage = taskStageRepository.findFirstByOrderByIdAsc().orElse(null);
                    if (defaultStage != null) t.setTaskStage(defaultStage);
                }
            }
            t.setApprovedByAdmin(true);
            t.setApprovedAt(java.time.Instant.now());
            t.setApprovedBy(createdBy);

        } else {
            // Creator is employee
            if (project.isTasksNeedAdminApproval()) {
                // Force WAITING state regardless of provided taskStageId
                t.setStatusEnum("Waiting");
                TaskStage waitingStage = taskStageRepository.findByName("Waiting").orElse(null);
                if (waitingStage != null) t.setTaskStage(waitingStage);
                t.setApprovedByAdmin(false);
            } else {
                // Project doesn't require admin approval -> honor employee-provided stage (if any)
                if (requestedTaskStage != null) {
                    t.setTaskStage(requestedTaskStage);
                    if (requestedTaskStage.getName() != null && !requestedTaskStage.getName().isBlank()) {
                        t.setStatusEnum(requestedTaskStage.getName());
                    }
                } else {
                    if (t.getStatusEnum() == null || t.getStatusEnum().isBlank()) {
                        t.setStatusEnum("Incomplete");
                    }
                    if (t.getTaskStage() == null) {
                        TaskStage defaultStage = taskStageRepository.findFirstByOrderByIdAsc().orElse(null);
                        if (defaultStage != null) t.setTaskStage(defaultStage);
                    }
                }
                // Mark as implicitly approved since project doesn't require admin approval
                t.setApprovedByAdmin(true);
                t.setApprovedAt(java.time.Instant.now());
                t.setApprovedBy(createdBy);
            }
        }

        // ----- Additional validations -----
        if (t.getMilestoneId() != null) {
            ProjectMilestone milestone = milestoneRepository.findById(t.getMilestoneId())
                    .orElseThrow(() -> new BadRequestException("Milestone not found: " + t.getMilestoneId()));
            if (!projectId.equals(milestone.getProjectId())) {
                throw new BadRequestException("Milestone does not belong to project");
            }
        }

        if (req.getLabelIds() != null && !req.getLabelIds().isEmpty()) {
            List<Label> labels = labelRepository.findAllById(req.getLabelIds());
            List<Label> validLabels = labels.stream()
                    .filter(label -> label.getProjectId() != null && label.getProjectId().equals(projectId))
                    .collect(Collectors.toList());
            t.setLabels(new HashSet<>(validLabels));
        }

        if (Boolean.TRUE.equals(t.isDependent()) && t.getDependentTaskId() != null) {
            if (t.getDependentTaskId().equals(t.getId())) throw new BadRequestException("Task cannot depend on itself");
            Task dependent = taskRepository.findById(t.getDependentTaskId())
                    .orElseThrow(() -> new BadRequestException("Dependent task not found: " + t.getDependentTaskId()));
            if (!projectId.equals(dependent.getProjectId())) {
                throw new BadRequestException("Dependent task does not belong to same project");
            }
        }

        // only keep employees assigned to project
        if (t.getAssignedEmployeeIds() != null && !t.getAssignedEmployeeIds().isEmpty()) {
            List<String> notAssignedToProject = new ArrayList<>();
            List<String> validEmployees = new ArrayList<>();
            for (String empId : t.getAssignedEmployeeIds()) {
                if (project.getAssignedEmployeeIds() != null && project.getAssignedEmployeeIds().contains(empId)) {
                    validEmployees.add(empId);
                } else {
                    notAssignedToProject.add(empId);
                }
            }
            t.setAssignedEmployeeIds(new HashSet<>(validEmployees));
            if (!notAssignedToProject.isEmpty()) {
                log.warn("Employees {} are not assigned to project {}. They were not assigned to the task.",
                        notAssignedToProject, projectId);
            }
        }

        if (req.getTimeEstimateMinutes() != null) {
            t.setTimeEstimateMinutes(req.getTimeEstimateMinutes());
        }

        // Persist
        Task saved = taskRepository.save(t);

        // File upload non-fatal
        if (req.getTaskFile() != null && !req.getTaskFile().isEmpty()) {
            try {
                uploadFileInNewTransaction(saved.getId(), req.getTaskFile(), createdBy);
            } catch (Exception e) {
                log.error("Failed to upload task file for task: " + saved.getId(), e);
            }
        }

        activityService.record(projectId, createdBy, "TASK_CREATED", String.valueOf(saved.getId()));

        return enrichTaskDto(saved);
    }

    @Override
    public TaskDto get(Long projectId, Long taskId, String requesterId) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!t.getProjectId().equals(projectId)) throw new NotFoundException("Task not found in project");

        // Return enriched TaskDto
        return enrichTaskDto(t);
    }

    @Override
    @Transactional
    public TaskDto update(Long projectId, Long taskId, TaskCreateRequest req, String updatedBy) {
        Task existingTask = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!existingTask.getProjectId().equals(projectId)) throw new BadRequestException("project mismatch");

        // ensure project exists
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        // Apply updates
        if (req.getTitle() != null) existingTask.setTitle(req.getTitle());
        if (req.getDescription() != null) existingTask.setDescription(req.getDescription());
        if (req.getStartDate() != null) existingTask.setStartDate(req.getStartDate());
        if (req.getDueDate() != null) existingTask.setDueDate(req.getDueDate());
        if (req.getNoDueDate() != null) existingTask.setNoDueDate(req.getNoDueDate());

        // Update TaskStage from taskStageId
        if (req.getTaskStageId() != null) {
            TaskStage taskStage = taskStageRepository.findById(req.getTaskStageId())
                    .orElseThrow(() -> new BadRequestException("TaskStage not found: " + req.getTaskStageId()));
            existingTask.setTaskStage(taskStage);
        }

        if (req.getMilestoneId() != null) existingTask.setMilestoneId(req.getMilestoneId());
        if (req.getPriority() != null) {
            try {
                existingTask.setPriority(TaskPriority.valueOf(req.getPriority()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid priority: " + req.getPriority());
            }
        }
        if (req.getIsPrivate() != null) existingTask.setPrivate(req.getIsPrivate());
        if (req.getTimeEstimateMinutes() != null) existingTask.setTimeEstimateMinutes(req.getTimeEstimateMinutes());
        if (req.getIsDependent() != null) existingTask.setDependent(req.getIsDependent());
        if (req.getDependentTaskId() != null) existingTask.setDependentTaskId(req.getDependentTaskId());

        // Update category properly - ONLY ONCE
        if (req.getCategoryId() != null) {
            if (req.getCategoryId().getId() != null) {
                // Fetch complete category from database
                TaskCategory category = taskCategoryRepository.findById(req.getCategoryId().getId())
                        .orElseThrow(() -> new BadRequestException("Category not found: " + req.getCategoryId().getId()));
                existingTask.setCategoryId(category);
                log.info("Updated category to ID: {} for task: {}", category.getId(), taskId);
            } else {
                // If categoryId object exists but ID is null, remove category
                existingTask.setCategoryId(null);
                log.info("Removed category from task: {}", taskId);
            }
        }
        // If req.getCategoryId() is null, don't change the existing category

        // Update assigned employees with project validation
        if (req.getAssignedEmployeeIds() != null) {
            List<String> notAssignedToProject = new ArrayList<>();
            List<String> validEmployees = new ArrayList<>();

            for (String empId : req.getAssignedEmployeeIds()) {
                if (project.getAssignedEmployeeIds() != null && project.getAssignedEmployeeIds().contains(empId)) {
                    validEmployees.add(empId);
                } else {
                    notAssignedToProject.add(empId);
                }
            }

            existingTask.setAssignedEmployeeIds(new HashSet<>(validEmployees));

            if (!notAssignedToProject.isEmpty()) {
                log.warn("Employees {} are not assigned to project {}. They were not assigned to the task.",
                        notAssignedToProject, projectId);
            }
        }

        // Update labels if provided
        if (req.getLabelIds() != null) {
            try {
                if (req.getLabelIds().isEmpty()) {
                    // Clear labels if empty array provided
                    existingTask.getLabels().clear();
                    log.info("Cleared all labels from task: {}", taskId);
                } else {
                    // Fetch and set new labels
                    List<Label> labels = labelRepository.findAllById(req.getLabelIds());

                    // Verify all labels belong to the same project
                    List<Label> validLabels = labels.stream()
                            .filter(label -> label.getProjectId() != null && label.getProjectId().equals(projectId))
                            .collect(Collectors.toList());

                    // Clear existing labels and add new ones
                    existingTask.getLabels().clear();
                    existingTask.getLabels().addAll(validLabels);

                    log.info("Updated {} labels for task {}", validLabels.size(), taskId);
                }
            } catch (Exception e) {
                log.warn("Failed to update labels for task {}: {}", taskId, e.getMessage());
            }
        }

        existingTask.setUpdatedBy(updatedBy);

        // Save and fetch fresh to avoid Hibernate proxy issues
        Task saved = taskRepository.save(existingTask);

        // Fetch fresh task with all relationships to avoid serialization issues
        Task freshTask = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("Task not found after update"));

        // Initialize lazy collections
        if (freshTask.getLabels() != null) {
            freshTask.getLabels().size(); // Force initialization
        }

        // Handle file upload if present
        if (req.getTaskFile() != null && !req.getTaskFile().isEmpty()) {
            try {
                fileService.uploadTaskFile(taskId, req.getTaskFile(), updatedBy);
            } catch (Exception e) {
                log.error("Failed to upload task file for task: " + taskId, e);
            }
        }

        activityService.record(projectId, updatedBy, "TASK_UPDATED", String.valueOf(saved.getId()));

        return enrichTaskDto(freshTask);
    }

    private TaskDto enrichTaskDto(Task task) {
        TaskDto dto = TaskMapper.toDto(task);

        // Enrich TaskStage data
        if (task.getTaskStage() != null) {
            dto.setTaskStageId(task.getTaskStage().getId());
        }

        // 1. Enrich assigned employees
        if (task.getAssignedEmployeeIds() != null && !task.getAssignedEmployeeIds().isEmpty()) {
            try {
                List<EmployeeMetaDto> assignedEmployees = new ArrayList<>();
                for (String empId : task.getAssignedEmployeeIds()) {
                    try {
                        EmployeeMetaDto employeeMeta = employeeClient.getMeta(empId);
                        if (employeeMeta != null) {
                            assignedEmployees.add(employeeMeta);
                        }
                    } catch (Exception e) {
                        log.debug("Failed to fetch employee meta for: {}", empId);
                    }
                }
                dto.setAssignedEmployees(assignedEmployees);
            } catch (Exception e) {
                log.warn("Failed to enrich assigned employees: {}", e.getMessage());
            }
        }

        // 2. Enrich labels - Check if labels are actually loaded
        if (task.getLabels() != null) {
            try {
                log.debug("Task {} has {} labels", task.getId(), task.getLabels().size());

                List<LabelDto> labelDtos = task.getLabels().stream()
                        .map(label -> {
                            LabelDto labelDto = new LabelDto();
                            labelDto.setId(label.getId());
                            labelDto.setName(label.getName());
                            labelDto.setColorCode(label.getColorCode());
                            // Add other label properties if available
                            if (label.getProjectId() != null) {
                                labelDto.setProjectId(label.getProjectId());
                            }
                            if (label.getDescription() != null) {
                                labelDto.setDescription(label.getDescription());
                            }
                            return labelDto;
                        })
                        .collect(Collectors.toList());
                dto.setLabels(labelDtos);
                log.debug("Successfully enriched {} labels for task {}", labelDtos.size(), task.getId());
            } catch (Exception e) {
                log.warn("Failed to enrich labels for task {}: {}", task.getId(), e.getMessage());
                dto.setLabels(new ArrayList<>());
            }
        } else {
            log.debug("Task {} has null labels collection", task.getId());
            dto.setLabels(new ArrayList<>());
        }

        // 3. Enrich milestone
        if (task.getMilestoneId() != null) {
            try {
                ProjectMilestone milestone = milestoneRepository.findById(task.getMilestoneId()).orElse(null);
                if (milestone != null) {
                    MilestoneDto milestoneDto = new MilestoneDto();
                    milestoneDto.setId(milestone.getId());
                    milestoneDto.setTitle(milestone.getTitle());
                    milestoneDto.setEndDate(milestone.getEndDate());
                    milestoneDto.setStartDate(milestone.getStartDate());
                    milestoneDto.setSummary(milestone.getSummary());
                    milestoneDto.setStatus(milestone.getStatus().toString());
                    milestoneDto.setMilestoneCost(milestone.getMilestoneCost());
                    dto.setMilestone(milestoneDto);
                }
            } catch (Exception e) {
                log.warn("Failed to enrich milestone: {}", e.getMessage());
            }
        }

        // 4. Enrich attachments
        try {
            List<FileMetaDto> attachments = fileService.listTaskFiles(task.getId());
            dto.setAttachments(attachments);
        } catch (Exception e) {
            log.warn("Failed to enrich attachments: {}", e.getMessage());
        }

        return dto;
    }

    @Override
    @Transactional
    public void delete(Long projectId, Long taskId, String deletedBy) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!t.getProjectId().equals(projectId)) throw new NotFoundException("Task not found");

        List<Subtask> subtasks = subtaskRepository.findByTaskId(taskId);
        log.info("Deleting {} subtasks for task: {}", subtasks.size(), taskId);
        subtaskRepository.deleteAll(subtasks);

        List<FileMeta> taskFiles = fileMetaRepository.findByTaskId(taskId);
        System.out.println("Deleting " + taskFiles.size() + " files for project: " + taskId);

        for (FileMeta file : taskFiles) {
            try {
                fileService.deleteFile(file.getId(), deletedBy);
            } catch (Exception e) {
                System.err.println("Failed to delete file: " + file.getId() + ", error: " + e.getMessage());
            }
        }
        taskRepository.deleteById(taskId);
        activityService.record(projectId, deletedBy, "TASK_DELETED", String.valueOf(taskId));
    }

    @Override
    public List<TaskDto> listByProject(Long projectId) {
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        return tasks.stream()
                .map(this::enrichTaskDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<TaskDto> listAssignedTo(String employeeId) {
        return taskRepository.findByAssignedEmployeeId(employeeId, PageRequest.of(0, 1000))
                .stream()
                .map(this::enrichTaskDtos) // ✅ FIX: Use enrichTaskDto instead of TaskMapper::toDto
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TaskDto changeStatus(Long projectId, Long taskId, Long taskStageId, String actor) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));

        // Change TaskStage
        TaskStage taskStage = taskStageRepository.findById(taskStageId)
                .orElseThrow(() -> new BadRequestException("TaskStage not found: " + taskStageId));
        t.setTaskStage(taskStage);

        Task saved = taskRepository.save(t);
        activityService.record(projectId, actor, "TASK_STATUS_CHANGED", taskStageId.toString());
        return TaskMapper.toDto(saved);
    }

    @Override
    @Transactional
    public TaskDto duplicate(Long projectId, Long taskId, String actor) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        Task copy = Task.builder()
                .title(t.getTitle() + " (copy)")
                .categoryId(t.getCategoryId())
                .projectId(t.getProjectId())
                .startDate(t.getStartDate())
                .dueDate(t.getDueDate())
                .noDueDate(t.isNoDueDate())
                .taskStage(t.getTaskStage()) // Copy TaskStage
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
        if (!"WAITING".equalsIgnoreCase(t.getStatusEnum())) throw new BadRequestException("Task not in waiting state");
        t.setStatusEnum("Incomplete");

        // Also update TaskStage to INCOMPLETE if exists
        try {
            TaskStage incompleteStage = taskStageRepository.findByName("Incomplete")
                    .orElse(null);
            if (incompleteStage != null) {
                t.setTaskStage(incompleteStage);
            }
        } catch (Exception e) {
            log.warn("Failed to set INCOMPLETE task stage: {}", e.getMessage());
        }

        Task saved = taskRepository.save(t);
        activityService.record(projectId, approver, "TASK_APPROVED", String.valueOf(taskId));
        return TaskMapper.toDto(saved);
    }

    @Override
    public List<TaskDto> getAll() {
        List<Task> tasks = taskRepository.findAll();
        // ✅ FIX: Use stream to enrich each task individually
        return tasks.stream()
                .map(this::enrichTaskDtos)
                .collect(Collectors.toList());
    }

    private TaskDto enrichTaskDtos(Task task) {
        TaskDto dto = TaskMapper.toDto(task);

        // Enrich TaskStage data
        if (task.getTaskStage() != null) {
            dto.setTaskStageId(task.getTaskStage().getId());
        }

        // 1. Enrich assigned employees
        if (task.getAssignedEmployeeIds() != null && !task.getAssignedEmployeeIds().isEmpty()) {
            try {
                List<EmployeeMetaDto> assignedEmployees = new ArrayList<>();
                for (String empId : task.getAssignedEmployeeIds()) {
                    try {
                        EmployeeMetaDto employeeMeta = employeeClient.getMeta(empId);
                        if (employeeMeta != null) {
                            assignedEmployees.add(employeeMeta);
                        }
                    } catch (Exception e) {
                        log.debug("Failed to fetch employee meta for: {}", empId);
                    }
                }
                dto.setAssignedEmployees(assignedEmployees);
            } catch (Exception e) {
                log.warn("Failed to enrich assigned employees: {}", e.getMessage());
            }
        }

        // 2. Enrich labels - Check if labels are actually loaded
        if (task.getLabels() != null) {
            try {
                log.debug("Task {} has {} labels", task.getId(), task.getLabels().size());

                List<LabelDto> labelDtos = task.getLabels().stream()
                        .map(label -> {
                            LabelDto labelDto = new LabelDto();
                            labelDto.setId(label.getId());
                            labelDto.setName(label.getName());
                            labelDto.setColorCode(label.getColorCode());
                            // Add other label properties if available
                            if (label.getProjectId() != null) {
                                labelDto.setProjectId(label.getProjectId());
                            }
                            if (label.getDescription() != null) {
                                labelDto.setDescription(label.getDescription());
                            }
                            return labelDto;
                        })
                        .collect(Collectors.toList());
                dto.setLabels(labelDtos);
                log.debug("Successfully enriched {} labels for task {}", labelDtos.size(), task.getId());
            } catch (Exception e) {
                log.warn("Failed to enrich labels for task {}: {}", task.getId(), e.getMessage());
                dto.setLabels(new ArrayList<>());
            }
        } else {
            log.debug("Task {} has null labels collection", task.getId());
            dto.setLabels(new ArrayList<>());
        }

        // 3. Enrich milestone
        if (task.getMilestoneId() != null) {
            try {
                ProjectMilestone milestone = milestoneRepository.findById(task.getMilestoneId()).orElse(null);
                if (milestone != null) {
                    MilestoneDto milestoneDto = new MilestoneDto();
                    milestoneDto.setId(milestone.getId());
                    milestoneDto.setTitle(milestone.getTitle());
                    milestoneDto.setEndDate(milestone.getEndDate());
                    milestoneDto.setStartDate(milestone.getStartDate());
                    milestoneDto.setSummary(milestone.getSummary());
                    milestoneDto.setStatus(milestone.getStatus().toString());
                    milestoneDto.setMilestoneCost(milestone.getMilestoneCost());
                    dto.setMilestone(milestoneDto);
                }
            } catch (Exception e) {
                log.warn("Failed to enrich milestone: {}", e.getMessage());
            }
        }

        // 4. Enrich attachments
        try {
            List<FileMetaDto> attachments = fileService.listTaskFiles(task.getId());
            dto.setAttachments(attachments);
        } catch (Exception e) {
            log.warn("Failed to enrich attachments: {}", e.getMessage());
        }

        return dto;
    }
/*
    @Override
    public TaskDto get(Long projectId, Long taskId, String requesterId) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        if (!t.getProjectId().equals(projectId)) throw new NotFoundException("Task not found in project");

        // Return enriched TaskDto
        return enrichTaskDto(t);
    }

 */

    @Override
    public void deleteTaskById(Long taskId, String deletedBy) {
        Task t = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));

        List<FileMeta> taskFiles = fileMetaRepository.findByTaskId(taskId);
        System.out.println("Deleting " + taskFiles.size() + " files for project: " + taskId);

        for (FileMeta file : taskFiles) {
            try {
                fileService.deleteFile(file.getId(), deletedBy);
            } catch (Exception e) {
                System.err.println("Failed to delete file: " + file.getId() + ", error: " + e.getMessage());
            }
        }
        taskRepository.deleteById(taskId);
        Long projectId = taskRepository.getProjectById(t.getProjectId());
        activityService.record(projectId, deletedBy, "TASK_DELETED", String.valueOf(taskId));
    }

    @Override
    public List<TaskDto> getAllWaititngTask(String Status) {
        return taskRepository.findByStatusName(Status).stream().map(TaskMapper::toDto).collect(Collectors.toList());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void uploadFileInNewTransaction(Long taskId, MultipartFile file, String uploadedBy) {
        try {
            fileService.uploadTaskFile(taskId, file, uploadedBy);
        } catch (Exception e) {
            log.error("File upload failed for task {}: {}", taskId, e.getMessage());
        }
    }
}