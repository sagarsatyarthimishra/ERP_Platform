package com.erp.employee_service.repository;

import com.erp.employee_service.entity.promotion.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    List<Promotion> findByEmployee_EmployeeId(String employeeId);
    List<Promotion> findAllByOrderByCreatedAtDesc();
}