package com.erp.project_service.controller;

import com.erp.project_service.dto.task.TaskCreateRequest;
import com.erp.project_service.dto.task.TaskDto;
import com.erp.project_service.service.interfaces.TaskService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService svc;

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @PostMapping
    public ResponseEntity<TaskDto> create(@PathVariable Long projectId, @RequestBody TaskCreateRequest req) {
        // both admin & employees allowed to create; service enforces waiting state if needed
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(201).body(svc.create(projectId, req, actor));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskDto> get(@PathVariable Long projectId, @PathVariable Long taskId) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.get(projectId, taskId, actor));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping
    public ResponseEntity<List<TaskDto>> list(@PathVariable Long projectId) {
        return ResponseEntity.ok(svc.listByProject(projectId));
    }
}
