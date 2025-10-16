package com.erp.lead_service.repository;

import com.erp.lead_service.entity.DealFollowUp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DealFollowUpRepository extends JpaRepository<DealFollowUp, Long> {
    List<DealFollowUp> findByDealIdOrderByNextDateAsc(Long dealId);
}
