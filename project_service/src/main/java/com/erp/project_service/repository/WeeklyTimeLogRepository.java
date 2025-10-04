package com.erp.project_service.repository;

import com.erp.project_service.entity.WeeklyTimeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WeeklyTimeLogRepository extends JpaRepository<WeeklyTimeLog, Long> {
    Optional<WeeklyTimeLog> findByEmployeeIdAndWeekStartDate(String employeeId, LocalDate weekStartDate);
    List<WeeklyTimeLog> findByEmployeeId(String employeeId);

}
