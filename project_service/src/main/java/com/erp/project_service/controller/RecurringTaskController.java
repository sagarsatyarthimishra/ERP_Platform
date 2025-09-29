package com.erp.project_service.controller;

import com.erp.project_service.dto.recurring.RecurringTaskDto;
import com.erp.project_service.security.SecurityUtils;
import com.erp.project_service.service.interfaces.RecurringTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects/{projectId}/recurring-tasks")
@RequiredArgsConstructor
public class RecurringTaskController {

    private final RecurringTaskService svc;

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping
    public ResponseEntity<List<RecurringTaskDto>> list(@PathVariable Long projectId) {
        return ResponseEntity.ok(svc.listByProject(projectId));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/{id}")
    public ResponseEntity<RecurringTaskDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(svc.get(id, SecurityUtils.getCurrentUserId()));
    }
}
