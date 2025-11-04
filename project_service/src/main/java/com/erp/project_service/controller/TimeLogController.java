package com.erp.project_service.controller;

import com.erp.project_service.dto.timesheet.TimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.TimeLogDto;
import com.erp.project_service.service.interfaces.TimeLogService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/timesheets")
@RequiredArgsConstructor
public class TimeLogController {

    private final TimeLogService svc;

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @PostMapping
    public ResponseEntity<TimeLogDto> create(@RequestBody TimeLogCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(201).body(svc.create(req, actor));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @PutMapping("/{id}")
    public ResponseEntity<TimeLogDto> update(@PathVariable Long id, @RequestBody TimeLogCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.update(id, req, actor));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        String actor = SecurityUtils.getCurrentUserId();
        svc.delete(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/me")
    public ResponseEntity<List<TimeLogDto>> myLogs() {
        String me = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.listByEmployee(me));
    }

    // NEW ENDPOINT: Only admin can see all timelogs
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping
    public ResponseEntity<List<TimeLogDto>> getAllTimeLogs() {
        return ResponseEntity.ok(svc.listAll());
    }

    // NEW ENDPOINT: Get time logs by project (Admin or assigned employees only)
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<TimeLogDto>> getTimeLogsByProject(@PathVariable Long projectId) {
        String actor = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.listByProject(projectId, actor));
    }


    /**
     * List timelogs for an employee
     * GET /api/timelogs/employee/{employeeId}
     *
     * - Admin can view any employee's timelogs.
     * - Employee can view their own timelogs (service enforces).
     */
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> listByEmployee(@PathVariable String employeeId) {
        try {
            List<TimeLogDto> list = svc.listByEmployee(employeeId);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Failed to fetch timelogs: " + e.getMessage());
        }
    }
}
