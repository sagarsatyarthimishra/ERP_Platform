package com.erp.project_service.repository;

import com.erp.project_service.entity.Project;
import com.erp.project_service.entity.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    boolean existsByShortCode(String shortCode);

    Page<Project> findByProjectStatus(ProjectStatus status, Pageable pageable);

    Page<Project> findByAssignedEmployeeIdsContains(String employeeId, Pageable pageable);
    boolean findByAssignedEmployeeIdsContains(String employeeIds);

    // ✅ FIX: Change return type to check if employee is assigned to project
    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Project p WHERE p.id = :projectId AND :employeeId MEMBER OF p.assignedEmployeeIds")
    boolean isEmployeeAssignedToProject(@Param("projectId") Long projectId, @Param("employeeId") String employeeId);

    // ✅ ALTERNATIVE: Find project by ID and check if employee is assigned
    @Query("SELECT p FROM Project p WHERE p.id = :projectId AND :employeeId MEMBER OF p.assignedEmployeeIds")
    Optional<Project> findProjectIfEmployeeAssigned(@Param("projectId") Long projectId, @Param("employeeId") String employeeId);

    // Simple find all projects for a given clientId (no pagination)

    List<Project> findByClientId(String clientId);

}
