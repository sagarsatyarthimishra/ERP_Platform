package com.erp.project_service.controller.admin;

import com.erp.project_service.dto.project.ProjectCreateRequest;
import com.erp.project_service.dto.project.ProjectDto;
import com.erp.project_service.dto.project.ProjectUpdateRequest;
import com.erp.project_service.service.interfaces.ProjectService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminProjectController {

    private final ProjectService projectService;

//    @PostMapping
//    public ResponseEntity<ProjectDto> create(@RequestBody ProjectCreateRequest req) {
//        String actor = SecurityUtils.getCurrentUserId();
//        ProjectDto dto = projectService.createProject(req, actor);
//        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
//    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProjectDto> create(
            @RequestParam("shortCode") String shortCode,
            @RequestParam("projectName") String projectName,
            @RequestParam("startDate") String startDate, // ✅ String mein lo
            @RequestParam("deadline") String deadline,   // ✅ String mein lo
            @RequestParam("noDeadline") boolean noDeadline,
            @RequestParam("projectCategory") String projectCategory,
            @RequestParam("departmentId") Long departmentId,
            @RequestParam("clientId") Long clientId,
            @RequestParam("projectSummary") String projectSummary,
            @RequestParam("tasksNeedAdminApproval") boolean tasksNeedAdminApproval,
            @RequestParam("currency") String currency,
            @RequestParam("projectBudget") BigDecimal projectBudget,
            @RequestParam("hoursEstimate") Integer hoursEstimate,
            @RequestParam("allowManualTimeLogs") boolean allowManualTimeLogs,
            @RequestParam("assignedEmployeeIds") String assignedEmployeeIds, // ✅ Comma-separated string
            @RequestParam(value = "companyFile", required = false) MultipartFile companyFile) {

        String actor = SecurityUtils.getCurrentUserId();

        // Parse comma-separated employee IDs
        Set<String> assignedEmployeeIdsSet = parseCommaSeparatedIds(assignedEmployeeIds);

        // Convert String dates to LocalDate
        LocalDate startDateParsed = LocalDate.parse(startDate);
        LocalDate deadlineParsed = LocalDate.parse(deadline);

        ProjectCreateRequest req = ProjectCreateRequest.builder()
                .shortCode(shortCode)
                .name(projectName)
                .startDate(startDateParsed)
                .deadline(deadlineParsed)
                .noDeadline(noDeadline)
                .category(projectCategory)
                .departmentId(departmentId)
                .clientId(clientId)
                .summary(projectSummary)
                .tasksNeedAdminApproval(tasksNeedAdminApproval)
                .currency(currency)
                .budget(projectBudget)
                .hoursEstimate(hoursEstimate)
                .allowManualTimeLogs(allowManualTimeLogs)
                .companyFile(companyFile)
                .assignedEmployeeIds(assignedEmployeeIdsSet)
                .build();

        ProjectDto dto = projectService.createProject(req, actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    private Set<String> parseCommaSeparatedIds(String employeeIds) {
        if (employeeIds == null || employeeIds.trim().isEmpty()) {
            return new HashSet<>();
        }

        // Remove any JSON artifacts if present
        String cleanIds = employeeIds.replaceAll("[\\[\\]\"]", "");

        return Arrays.stream(cleanIds.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toSet());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectDto> get(@PathVariable Long id) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(projectService.getProject(id, actor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectDto> update(@PathVariable Long id, @RequestBody ProjectUpdateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(projectService.updateProject(id, req, actor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        String actor = SecurityUtils.getCurrentUserId();
        projectService.deleteProject(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<?> addAssigned(@PathVariable Long id, @RequestBody List<String> employeeIds) {
        String actor = SecurityUtils.getCurrentUserId();
        projectService.addAssignedEmployees(id, employeeIds, actor);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/assign/{employeeId}")
    public ResponseEntity<?> removeAssigned(@PathVariable Long id, @PathVariable String employeeId) {
        String actor = SecurityUtils.getCurrentUserId();
        projectService.removeAssignedEmployee(id, employeeId, actor);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        String actor = SecurityUtils.getCurrentUserId();
        projectService.updateStatus(id, status, actor);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}/progress")
    public ResponseEntity<?> updateProgress(@PathVariable Long id, @RequestParam Integer percent) {
        String actor = SecurityUtils.getCurrentUserId();
        projectService.updateProgress(id, percent, actor);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<ProjectDto>> listAll() {
        // Admin listing all projects
        // For paging add params later
        return ResponseEntity.ok(projectService.listProjectsForEmployee(SecurityUtils.getCurrentUserId(), 0, 1000));
    }
}
