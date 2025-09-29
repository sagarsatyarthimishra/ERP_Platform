package com.erp.project_service.repository;

import com.erp.project_service.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectId(Long projectId);

    @Query("select t from Task t join t.assignedEmployeeIds a where a = :employeeId")
    Page<Task> findByAssignedEmployeeId(@Param("employeeId") String employeeId, Pageable pageable);

    @Query("select t from Task t where t.projectId = :projectId and (:statusId is null or t.statusId = :statusId)")
    Page<Task> findByProjectIdAndStatusId(@Param("projectId") Long projectId,
                                          @Param("statusId") Long statusId,
                                          Pageable pageable);

    // find tasks waiting for approval
    @Query("select t from Task t where t.statusEnum = 'WAITING'")
    Page<Task> findWaitingTasks(Pageable pageable);

    // find tasks by dependentTaskId
    List<Task> findByDependentTaskId(Long dependentTaskId);
}
