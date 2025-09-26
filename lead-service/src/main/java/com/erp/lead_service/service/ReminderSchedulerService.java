package com.erp.lead_service.service;

import com.erp.lead_service.entity.DealFollowup;

public interface ReminderSchedulerService {
    void scheduleFollowupReminder(DealFollowup followup, String authHeader);
}
