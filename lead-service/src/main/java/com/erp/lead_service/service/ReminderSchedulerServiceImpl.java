package com.erp.lead_service.service;

import com.erp.lead_service.client.NotificationClient;
import com.erp.lead_service.dto.dto.notification.SendNotificationManyDto;
import com.erp.lead_service.entity.Deal;
import com.erp.lead_service.entity.DealFollowup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReminderSchedulerServiceImpl implements ReminderSchedulerService {

    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(2);
    private final NotificationClient notificationClient;

    @Override
    public void scheduleFollowupReminder(DealFollowup followup, String authHeader) {
        if (followup == null || followup.getNextDate() == null) return;

        LocalDate date = followup.getNextDate();
        LocalTime time = parseTimeOrDefault(followup.getStartTime(), LocalTime.of(9, 0));
        ZonedDateTime runAt = ZonedDateTime.of(date, time, ZoneId.systemDefault());
        long delayMs = Math.max(0, Duration.between(ZonedDateTime.now(), runAt).toMillis());

        final String token = (authHeader != null) ? authHeader : "";

        executor.schedule(() -> {
            try {
                Deal deal = followup.getDeal();
                if (deal == null) {
                    log.warn("Followup {} has no deal attached. Skipping reminder.", followup.getId());
                    return;
                }

                // ✅ Collect watchers safely
                List<String> watcherIds = new ArrayList<>();
                if (deal.getDealWatchers() != null) {
                    for (Object w : deal.getDealWatchers()) {
                        if (w != null) {
                            String id = w.toString().trim();
                            if (!id.isEmpty()) watcherIds.add(id);
                        }
                    }
                }

                if (watcherIds.isEmpty()) {
                    log.info("Deal {} has no watchers; no reminder sent.", deal.getId());
                    return;
                }

                String title = "Deal Follow-up Reminder";
                String message = (followup.getRemarks() != null && !followup.getRemarks().isBlank())
                        ? followup.getRemarks()
                        : "Follow-up scheduled.";
                String type = "FOLLOWUP_REMINDER";

                // Use send-many for watchers
                SendNotificationManyDto many = new SendNotificationManyDto();
                many.setReceiverEmployeeIds(watcherIds);
                many.setTitle(title);
                many.setMessage(message + " (Deal ID: " + deal.getId() + ")");
                many.setType(type);

                notificationClient.sendMany(many, token);
                log.info("Followup reminder sent to {} watcher(s) for deal {}", watcherIds.size(), deal.getId());

            } catch (Exception e) {
                log.error("Failed to send followup reminder: {}", e.getMessage(), e);
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private LocalTime parseTimeOrDefault(String hhmm, LocalTime def) {
        try {
            return (hhmm != null && !hhmm.isBlank()) ? LocalTime.parse(hhmm) : def;
        } catch (Exception e) {
            return def;
        }
    }
}
