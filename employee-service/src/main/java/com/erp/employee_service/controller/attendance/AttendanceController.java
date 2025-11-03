package com.erp.employee_service.controller.attendance;

import com.erp.employee_service.dto.attendance.*;
import com.erp.employee_service.entity.Employee;
import com.erp.employee_service.entity.attendance.Attendance;
import com.erp.employee_service.exception.ResourceNotFoundException;
import com.erp.employee_service.repository.AttendanceRepository;
import com.erp.employee_service.repository.EmployeeRepository;
import com.erp.employee_service.service.attendance.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/employee/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;

    public AttendanceController(AttendanceService attendanceService,
                                EmployeeRepository employeeRepository,
                                AttendanceRepository attendanceRepository) {
        this.attendanceService = attendanceService;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
    }

    // ADMIN-only marking endpoints
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/mark")
    public ResponseEntity<Map<String, Map<LocalDate, String>>> markAttendance(@RequestBody BulkAttendanceRequest request) {
        try {
            Map<String, Map<LocalDate, String>> result = attendanceService.markAttendanceForEmployees(
                    request.getEmployeeIds(),
                    request.getDates(),
                    request.getPayload(),
                    request.isOverwrite(),
                    request.getMarkedBy()
            );
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/mark/by-employees")
    public ResponseEntity<Map<String, Map<LocalDate, String>>> markAttendanceByEmployees(@RequestBody BulkByEmployeesRequest request) {
        try {
            Map<String, Map<LocalDate, String>> result = attendanceService.markAttendanceForEmployees(
                    request.getEmployeeIds(),
                    request.getDates(),
                    request.getPayload(),
                    request.isOverwrite(),
                    request.getMarkedBy()
            );
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/mark/month")
    public ResponseEntity<Map<String, Map<LocalDate, String>>> markAttendanceForMonth(@RequestBody MonthAttendanceRequest request) {
        try {
            Map<String, Map<LocalDate, String>> result = attendanceService.markAttendanceForMonth(
                    request.getYear(),
                    request.getMonth(),
                    request.getEmployeeIds(),
                    request.getPayload(),
                    request.isOverwrite(),
                    request.getMarkedBy()
            );
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /*
      It give all attendance
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/GetAllAttendance")
    public ResponseEntity<List<AttendanceDTO>> getAllAttendance() {
        return ResponseEntity.ok().body(attendanceService.getAllSavedAttendance());
    }

    /**
     * ADMIN: get saved attendance rows between dates for list of employees
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/between")
    public ResponseEntity<List<AttendanceMarkResult>> getBetween(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam("employeeIds") List<String> employeeIds
    ) {
        try {
            List<AttendanceMarkResult> result = attendanceService.getAttendanceBetween(from, to, employeeIds);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * EMPLOYEE: get their saved attendance rows (all)
     */
    @PreAuthorize("hasRole('EMPLOYEE') or hasRole('ADMIN')")
    @GetMapping("/me")
    public ResponseEntity<List<AttendanceMarkResult>> getMyAllAttendance(Authentication authentication) {
        try {
            String empId = authentication.getName(); // JWT principal = employeeId
            Employee emp = employeeRepository.findById(empId)
                    .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + empId));

            List<AttendanceMarkResult> result = attendanceService.getAllSavedAttendanceForEmployee(emp);
            return ResponseEntity.ok(result);
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get attendance summary for an employee
     */
    @PreAuthorize("hasRole('EMPLOYEE') or hasRole('ADMIN')")
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getAttendanceSummary(
            @RequestParam(value = "employeeId", required = false) String employeeId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication) {

        try {
            // If employeeId not provided, use the authenticated user's ID
            if (employeeId == null) {
                employeeId = authentication.getName();
            }

            Map<String, Object> summary = attendanceService.getAttendanceSummary(employeeId, from, to);
            return ResponseEntity.ok(summary);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Check if attendance exists for an employee on a specific date
     */
    @PreAuthorize("hasRole('EMPLOYEE') or hasRole('ADMIN')")
    @GetMapping("/exists")
    public ResponseEntity<Boolean> checkAttendanceExists(
            @RequestParam("employeeId") String employeeId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        boolean exists = attendanceRepository.existsByEmployeeIdAndDate(employeeId, date);
        return ResponseEntity.ok(exists);
    }

    /**
     * Delete attendance for specific employee and date
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete")
    public ResponseEntity<Void> deleteAttendance(
            @RequestParam("employeeId") String employeeId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        try {
            attendanceService.deleteAttendance(employeeId, date);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get attendance calendar for employee - returns all dates in range with attendance status
     */
    @PreAuthorize("hasRole('EMPLOYEE') or hasRole('ADMIN')")
    @GetMapping("/calendar")
    public ResponseEntity<Map<LocalDate, AttendanceMarkResult>> getAttendanceCalendar(
            @RequestParam(value = "employeeId", required = false) String employeeId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication) {

        try {
            // If employeeId not provided, use the authenticated user's ID
            if (employeeId == null) {
                employeeId = authentication.getName();
            }

            Map<LocalDate, AttendanceMarkResult> calendar = attendanceService.getAttendanceCalendar(employeeId, from, to);
            return ResponseEntity.ok(calendar);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/{employeeId}/all-saved")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<?> getAllSavedAttendanceForEmployee(@PathVariable String employeeId) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElse(null);

        if (emp == null) {
            return ResponseEntity.badRequest().body("Employee not found: " + employeeId);
        }

        List<AttendanceMarkResult> results = attendanceService.getAllSavedAttendanceForEmployee(emp);
        return ResponseEntity.ok(results);
    }

}