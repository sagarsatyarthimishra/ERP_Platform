package com.erp.lead_service.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class FollowupRequestDto {
    private LocalDate nextDate;
    private String startTime; // HH:mm
    private String remarks;
    private Boolean sendReminder;
}
