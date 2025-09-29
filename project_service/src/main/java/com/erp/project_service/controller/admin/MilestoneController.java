package com.erp.project_service.controller.admin;

import com.erp.project_service.dto.milestone.MilestoneCreateRequest;
import com.erp.project_service.dto.milestone.MilestoneDto;
import com.erp.project_service.service.interfaces.MilestoneService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/projects/{projectId}/milestones")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class MilestoneController {

    private final MilestoneService svc;

    @PostMapping
    public ResponseEntity<MilestoneDto> create(@PathVariable Long projectId, @RequestBody MilestoneCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(201).body(svc.create(projectId, req, actor));
    }

    @GetMapping
    public ResponseEntity<List<MilestoneDto>> list(@PathVariable Long projectId) {
        return ResponseEntity.ok(svc.listByProject(projectId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MilestoneDto> get(@PathVariable Long projectId, @PathVariable Long id) {
        return ResponseEntity.ok(svc.get(projectId, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MilestoneDto> update(@PathVariable Long projectId, @PathVariable Long id, @RequestBody MilestoneCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.update(projectId, id, req, actor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long projectId, @PathVariable Long id) {
        String actor = SecurityUtils.getCurrentUserId();
        svc.delete(projectId, id, actor);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<MilestoneDto> changeStatus(@PathVariable Long projectId, @PathVariable Long id, @RequestParam String status) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.changeStatus(projectId, id, status, actor));
    }
}
