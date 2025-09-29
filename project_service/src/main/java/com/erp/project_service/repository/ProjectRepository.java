package com.erp.project_service.repository;

import com.erp.project_service.entity.Project;
import com.erp.project_service.entity.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    boolean existsByShortCode(String shortCode);

    Page<Project> findByProjectStatus(ProjectStatus status, Pageable pageable);

    Page<Project> findByAssignedEmployeeIdsContains(String employeeId, Pageable pageable);
}
