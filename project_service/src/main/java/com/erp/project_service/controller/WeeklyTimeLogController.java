package com.erp.project_service.controller;

import com.erp.project_service.dto.timesheet.WeeklyTimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogDto;
import com.erp.project_service.service.interfaces.WeeklyTimeLogService;
import com.erp.project_service.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/weekly-timesheets")
@RequiredArgsConstructor
public class WeeklyTimeLogController {

    private final WeeklyTimeLogService svc;

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @PostMapping
    public ResponseEntity<WeeklyTimeLogDto> createOrUpdate(@RequestBody WeeklyTimeLogCreateRequest req) {
        String actor = SecurityUtils.getCurrentUserId();
        // if employee, ensure req.employeeId == actor or service will validate
        req.setEmployeeId(actor);
        return ResponseEntity.status(201).body(svc.createOrUpdateWeekly(req, actor));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/me")
    public ResponseEntity<WeeklyTimeLogDto> myWeek(@RequestParam("weekStartDate") java.time.LocalDate weekStartDate) {
        String me = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.getByEmployeeAndWeek(me, weekStartDate));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_EMPLOYEE')")
    @GetMapping("/me/all")
    public ResponseEntity<List<WeeklyTimeLogDto>> myWeekAll() {
        String me = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(svc.getByEmployeeAndWeekAll(me));
    }
}
