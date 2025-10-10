package com.erp.project_service.controller;

import com.erp.project_service.entity.TaskUserState;
import com.erp.project_service.security.SecurityUtils;
import com.erp.project_service.service.TaskUserStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class TaskPinController {
    private final TaskUserStateService service;

    // Admin & Employee both can pin for themselves (per-user)
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @PostMapping("/tasks/{taskId}/pin")
    public ResponseEntity<Void> pin(@PathVariable Long taskId, Authentication auth) {
        String actor = SecurityUtils.getCurrentUserId();
        service.pin(taskId, actor, auth);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @DeleteMapping("/tasks/{taskId}/pin")
    public ResponseEntity<Void> unpin(@PathVariable Long taskId, Authentication auth) {
        String actor = SecurityUtils.getCurrentUserId();
        service.unpin(taskId, actor, auth);
        return ResponseEntity.noContent().build();
    }

    // optional: My pinned tasks list (for pinned screen)
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/tasks/pinned")
    public ResponseEntity<List<TaskUserState>> myPinned() {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(service.listPinned(actor));
    }
}
