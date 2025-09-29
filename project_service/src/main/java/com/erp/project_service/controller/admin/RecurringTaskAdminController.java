package com.erp.project_service.controller.admin;

import com.erp.project_service.dto.recurring.RecurringTaskCreateRequest;
import com.erp.project_service.dto.recurring.RecurringTaskDto;
import com.erp.project_service.service.interfaces.RecurringTaskService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/recurring-tasks")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class RecurringTaskAdminController {

    private final RecurringTaskService svc;

    @PostMapping
    public ResponseEntity<RecurringTaskDto> create(@RequestBody RecurringTaskCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(201).body(svc.create(req, actor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RecurringTaskDto> update(@PathVariable Long id, @RequestBody RecurringTaskCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.update(id, req, actor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        String actor = SecurityUtils.getCurrentUserId();
        svc.delete(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<RecurringTaskDto> changeStatus(@PathVariable Long id, @RequestParam String status) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.changeStatus(id, status, actor));
    }

    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<RecurringTaskDto>> listByProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(svc.listByProject(projectId));
    }
}
