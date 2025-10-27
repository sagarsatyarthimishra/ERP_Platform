package com.erp.project_service.controller;

import com.erp.project_service.dto.project.ProjectDto;
import com.erp.project_service.mapper.ProjectDtoEnricher;
import com.erp.project_service.service.interfaces.ProjectService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectDtoEnricher enricher;

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/{id}")
    public ResponseEntity<ProjectDto> get(@PathVariable Long id) {
        String requester = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(projectService.getProject(id, requester));
    }

//    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
//    @GetMapping
//    public ResponseEntity<List<ProjectDto>> listAssigned(@RequestParam(defaultValue = "0") int page,
//                                                         @RequestParam(defaultValue = "50") int size) {
//        String employeeId = SecurityUtils.getCurrentUserId();
//        return ResponseEntity.ok(projectService.listProjectsForEmployee(employeeId, page, size));
//    }


    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping
    public ResponseEntity<List<ProjectDto>> listAssigned(@RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "50") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        List<ProjectDto> list = projectService.listProjectsForEmployee(userId, page, size);
        return ResponseEntity.ok(enricher.enrichMany(list, userId)); // 🔽
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/{id}/metrics")
    public ResponseEntity<ProjectDto> metrics(@PathVariable Long id) {
        String requester = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(projectService.getProjectWithMetrics(id, requester));
    }
    @GetMapping("/AllProject")
    public ResponseEntity<List<ProjectDto>> listAllProject() {
        List<ProjectDto> list = projectService.getAll();
        return ResponseEntity.ok(enricher.enrichMany(list, SecurityUtils.getCurrentUserId()));
    }
}
