package com.erp.lead_service.repository;

import com.erp.lead_service.entity.DealFollowup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DealFollowupRepository extends JpaRepository<DealFollowup, Long> {
    List<DealFollowup> findByDealIdOrderByNextDateAsc(Long dealId);
}
