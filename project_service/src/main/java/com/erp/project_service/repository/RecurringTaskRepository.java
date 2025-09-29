package com.erp.project_service.repository;

import com.erp.project_service.entity.RecurringTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecurringTaskRepository extends JpaRepository<RecurringTask, Long> {
    List<RecurringTask> findByProjectId(Long projectId);
    Page<RecurringTask> findByAssignedEmployeeIdsContains(String employeeId, Pageable pageable);
}
