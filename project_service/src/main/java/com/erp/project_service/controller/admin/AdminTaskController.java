package com.erp.project_service.controller.admin;

import com.erp.project_service.dto.task.TaskCreateRequest;
import com.erp.project_service.dto.task.TaskDto;
import com.erp.project_service.service.interfaces.TaskCopyService;
import com.erp.project_service.service.interfaces.TaskService;
import com.erp.project_service.security.SecurityUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/admin/projects/{projectId}/tasks")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminTaskController {

    private final TaskService svc;
    private final TaskCopyService taskCopyService;

    @PostMapping
    public ResponseEntity<TaskDto> create(@PathVariable Long projectId, @RequestBody TaskCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(201).body(svc.create(projectId, req, actor));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<TaskDto> update(@PathVariable Long projectId, @PathVariable Long taskId, @RequestBody TaskCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.update(projectId, taskId, req, actor));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<?> delete(@PathVariable Long projectId, @PathVariable Long taskId) {
        String actor = SecurityUtils.getCurrentUserId();
        svc.delete(projectId, taskId, actor);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskDto> changeStatus(@PathVariable Long projectId, @PathVariable Long taskId, @RequestParam Long statusId) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.changeStatus(projectId, taskId, statusId, actor));
    }

    @PostMapping("/{taskId}/duplicate")
    public ResponseEntity<TaskDto> duplicate(@PathVariable Long projectId, @PathVariable Long taskId) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.duplicate(projectId, taskId, actor));
    }

    @PostMapping("/{taskId}/approve")
    public ResponseEntity<TaskDto> approve(@PathVariable Long projectId, @PathVariable Long taskId) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.approveWaitingTask(projectId, taskId, actor));
    }

    @GetMapping
    public ResponseEntity<List<TaskDto>> list(@PathVariable Long projectId) {
        return ResponseEntity.ok(svc.listByProject(projectId));
    }

    @PostMapping("/{taskId}/copy-links")
    public ResponseEntity<java.util.Map<String,String>> createCopyLink(@PathVariable Long projectId, @PathVariable Long taskId) throws JsonProcessingException {
        // fetch task, build TaskDto via TaskMapper + enrich as needed
        TaskDto t = svc.get(projectId, taskId, SecurityUtils.getCurrentUserId());
        String snapshot = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(t);
        UUID key = taskCopyService.createCopy(projectId, taskId, snapshot, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(Map.of("link", "/task-copy/" + key.toString()));
    }

}
