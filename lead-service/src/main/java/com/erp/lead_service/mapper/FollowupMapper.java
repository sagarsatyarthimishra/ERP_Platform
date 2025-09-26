package com.erp.lead_service.mapper;

import com.erp.lead_service.dto.FollowupResponseDto;
import com.erp.lead_service.entity.DealFollowup;
import org.springframework.stereotype.Component;

@Component
public class FollowupMapper {

    public FollowupResponseDto toDto(DealFollowup followup) {
        if (followup == null) return null;

        FollowupResponseDto dto = new FollowupResponseDto();
        dto.setId(followup.getId());
        dto.setNextDate(followup.getNextDate());
        dto.setStartTime(followup.getStartTime());
        dto.setRemarks(followup.getRemarks());
        dto.setSendReminder(followup.getSendReminder());
        dto.setReminderScheduled(followup.getReminderScheduled());

        // Deal ka sirf ID rakhen, pure object nahin
        if (followup.getDeal() != null) {
            dto.setDealId(followup.getDeal().getId());
        }

        return dto;
    }
}