package com.erp.lead_service.service;

import com.erp.lead_service.dto.FollowupRequestDto;
import com.erp.lead_service.dto.FollowupResponseDto;

import java.util.List;

public interface DealFollowupService {
    FollowupResponseDto addFollowup(Long dealId, FollowupRequestDto dto, String authHeader);
    List<FollowupResponseDto> listFollowups(Long dealId, String authHeader);
    void deleteFollowup(Long dealId, Long followupId, String authHeader);
}
