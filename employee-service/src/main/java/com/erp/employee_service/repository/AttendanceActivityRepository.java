package com.erp.employee_service.repository;

import com.erp.employee_service.entity.Employee;
import com.erp.employee_service.entity.attendance.AttendanceActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceActivityRepository extends JpaRepository<AttendanceActivity, Long> {
    List<AttendanceActivity> findByEmployeeAndDateOrderByCreatedAtAsc(Employee employee, LocalDate date);
    List<AttendanceActivity> findByEmployeeAndDateBetweenOrderByDateAscCreatedAtAsc(Employee employee, LocalDate from, LocalDate to);
}
