package com.erp.project_service.service.impl;

import com.erp.project_service.client.ClientClient;
import com.erp.project_service.client.EmployeeClient;
import com.erp.project_service.dto.common.ClientMetaDto;
import com.erp.project_service.dto.common.EmployeeMetaDto;
import com.erp.project_service.dto.file.FileMetaDto;
import com.erp.project_service.dto.project.ProjectCreateRequest;
import com.erp.project_service.dto.project.ProjectDto;
import com.erp.project_service.dto.project.ProjectUpdateRequest;
import com.erp.project_service.entity.FileMeta;
import com.erp.project_service.entity.Project;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.FileMetaMapper;
import com.erp.project_service.mapper.ProjectMapper;
import com.erp.project_service.repository.FileMetaRepository;
import com.erp.project_service.repository.ProjectMilestoneRepository;
import com.erp.project_service.repository.ProjectRepository;
import com.erp.project_service.repository.TimeLogRepository;
import com.erp.project_service.service.interfaces.FileService;
import com.erp.project_service.service.interfaces.ProjectService;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.notification.NotificationHelperService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final FileMetaRepository fileMetaRepository;
    private final EmployeeClient employeeClient;
    private final ClientClient clientClient;
    private final ProjectActivityService activityService;
    private final TimeLogRepository timeLogRepository;
    private final ProjectMilestoneRepository projectMilestoneRepository;
    private final FileService fileService;
    private final NotificationHelperService notificationHelper; // NEW

    @Override
@Transactional
public ProjectDto createProject(ProjectCreateRequest req, String createdBy) {
    // Create project first
    Project p = ProjectMapper.toEntity(req);
    p.setCreatedBy(createdBy);
    p.setAddedBy(createdBy);
    Project saved = projectRepository.save(p);

    // Handle file upload if present
    if (req.getCompanyFile() != null && !req.getCompanyFile().isEmpty()) {
        uploadCompanyFile(req.getCompanyFile(), saved.getId(), createdBy);
    }

    // NEW: Send notifications to assigned employees
    if (req.getAssignedEmployeeIds() != null && !req.getAssignedEmployeeIds().isEmpty()) {
        notificationHelper.notifyProjectAssigned(createdBy,
                new ArrayList<>(req.getAssignedEmployeeIds()),
                req.getName(),
                saved.getId()
        );
    }

    activityService.record(saved.getId(), createdBy, "PROJECT_CREATED", null);
    return enrich(ProjectMapper.toDto(saved));
}

    private void uploadCompanyFile(MultipartFile companyFile, Long projectId, String uploadedBy) {
        try {
            // Use existing file service to upload
            fileService.uploadProjectFile(projectId, companyFile, uploadedBy);
        } catch (Exception e) {
            // Log error but don't fail project creation
            System.err.println("Failed to upload company file: " + e.getMessage());
            // You can throw exception here if you want to fail project creation on file upload failure
            // throw new RuntimeException("Failed to upload company file", e);
        }
    }


    @Override
    public ProjectDto getProject(Long id, String requesterId) {
        Project p = projectRepository.findById(id).orElseThrow(() -> new NotFoundException("Project not found"));
        return enrich(ProjectMapper.toDto(p));
    }

    @Override
    @Transactional
    public ProjectDto updateProject(Long id, ProjectUpdateRequest req, String updatedBy) {
        Project p = projectRepository.findById(id).orElseThrow(() -> new NotFoundException("Project not found"));

        // Apply all updates using ProjectMapper
        ProjectMapper.applyUpdate(req, p);
        p.setUpdatedBy(updatedBy);

        Project saved = projectRepository.save(p);

        // Handle file upload if present during update
        if (req.getCompanyFile() != null && !req.getCompanyFile().isEmpty()) {
            uploadCompanyFile(req.getCompanyFile(), saved.getId(), updatedBy);
        }

        activityService.record(saved.getId(), updatedBy, "PROJECT_UPDATED", null);
        return enrich(ProjectMapper.toDto(saved));
    }

    @Transactional
    @Override
    public List<Project> getAll(){
     return projectRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteProject(Long id, String deletedBy) {
        // ✅ FIX: First get the project to check existence
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        // ✅ FIX: Delete associated files first
        List<FileMeta> projectFiles = fileMetaRepository.findByProjectId(id);
        System.out.println("Deleting " + projectFiles.size() + " files for project: " + id);

        for (FileMeta file : projectFiles) {
            try {
                fileService.deleteFile(file.getId(), deletedBy);
            } catch (Exception e) {
                System.err.println("Failed to delete file: " + file.getId() + ", error: " + e.getMessage());
                // Continue with other files even if one fails
            }
        }

        // ✅ Now delete the project
        projectRepository.deleteById(id);
        activityService.record(id, deletedBy, "PROJECT_DELETED", null);
    }

    @Override
    public List<ProjectDto> listProjectsForEmployee(String employeeId, int page, int size) {
        // TODO: implement pagination; naive implementation below
        return projectRepository.findAll().stream()
                .filter(p -> p.getAssignedEmployeeIds().contains(employeeId))
                .map(ProjectMapper::toDto)
                .map(this::enrich)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addAssignedEmployees(Long projectId, List<String> employeeIds, String actor) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
        p.getAssignedEmployeeIds().addAll(employeeIds);
        projectRepository.save(p);
        // NEW: Send notifications to newly assigned employees
        Project project = projectRepository.findById(projectId).orElse(null);
        if (project != null) {
            notificationHelper.notifyProjectAssigned(actor, employeeIds, project.getName(), projectId);
        }
        activityService.record(projectId, actor, "PROJECT_ASSIGNED_EMPLOYEES_ADDED", String.join(",", employeeIds));
    }

    @Override
    @Transactional
    public void removeAssignedEmployee(Long projectId, String employeeId, String actor) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
        p.getAssignedEmployeeIds().remove(employeeId);
        projectRepository.save(p);
        activityService.record(projectId, actor, "PROJECT_ASSIGNED_EMPLOYEE_REMOVED", employeeId);
    }

    @Override
    public void updateStatus(Long projectId, String status, String actor) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
        p.setProjectStatus(Enum.valueOf(com.erp.project_service.entity.ProjectStatus.class, status));
        projectRepository.save(p);
        activityService.record(projectId, actor, "PROJECT_STATUS_UPDATED", status);
    }

    @Override
    public void updateProgress(Long projectId, Integer percent, String actor) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
        p.setProgressPercent(percent);
        projectRepository.save(p);
        activityService.record(projectId, actor, "PROJECT_PROGRESS_UPDATED", percent.toString());
    }

    @Override
    public ProjectDto getProjectWithMetrics(Long projectId, String requesterId) {
        ProjectDto dto = getProject(projectId, requesterId);

        Long minutes = timeLogRepository.sumDurationMinutesByProjectId(projectId);
        dto.setTotalTimeLoggedMinutes(minutes == null ? 0L : minutes);

        java.math.BigDecimal expenses = projectMilestoneRepository.sumCostByProjectId(projectId);
        dto.setExpenses(expenses == null ? java.math.BigDecimal.ZERO : expenses);

        java.math.BigDecimal budget = dto.getBudget() == null ? java.math.BigDecimal.ZERO : dto.getBudget();
        dto.setEarning(budget);
        dto.setProfit(budget.subtract(dto.getExpenses() == null ? java.math.BigDecimal.ZERO : dto.getExpenses()));

        return dto;
    }


    // helper to call clients and attach meta + files
    private ProjectDto enrich(ProjectDto dto) {
        if (dto == null) return null;

        // client meta
        try {
            ClientMetaDto client = clientClient.getClients(dto.getClientId());
            dto.setClient(client);
        } catch (Exception ex) {
            System.err.println("Failed to fetch client: " + dto.getClientId() + ", error: " + ex.getMessage());
        }

        // assigned employees meta
        if (dto.getAssignedEmployeeIds() != null && !dto.getAssignedEmployeeIds().isEmpty()) {
            List<EmployeeMetaDto> list = dto.getAssignedEmployeeIds().stream()
                    .map(id -> {
                        try { return employeeClient.getMeta(id); } catch (Exception e) { return null; }
                    })
                    .filter(x -> x != null).collect(Collectors.toList());
            dto.setAssignedEmployees(list);
        }

        // ✅ FIX: Only get files for THIS specific project
        if (dto.getId() != null) {
            List<FileMetaDto> files = fileMetaRepository.findByProjectId(dto.getId()).stream()
                    .map(FileMetaMapper::toDto)
                    .collect(Collectors.toList());
            dto.setCompanyFiles(files);
        } else {
            dto.setCompanyFiles(new ArrayList<>());
        }

        return dto;
    }
}
