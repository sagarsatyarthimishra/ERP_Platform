package com.erp.project_service.repository;

import com.erp.project_service.entity.TimeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TimeLogRepository extends JpaRepository<TimeLog, Long> {
    List<TimeLog> findByEmployeeId(String employeeId);
    List<TimeLog> findByProjectId(Long projectId);
    List<TimeLog> findByTaskId(Long taskId);

    @Query("select sum(t.durationMinutes) from TimeLog t where t.projectId = :projectId")
    Long sumDurationMinutesByProjectId(Long projectId);


}
