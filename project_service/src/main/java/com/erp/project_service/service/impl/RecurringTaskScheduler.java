package com.erp.project_service.service.impl;

import com.erp.project_service.entity.RecurringTask;
import com.erp.project_service.repository.RecurringTaskRepository;
import com.erp.project_service.repository.TaskRepository;
import com.erp.project_service.entity.Task;
import com.erp.project_service.entity.RepeatUnit;
import com.erp.project_service.entity.RecurringStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Runs periodic check and generates tasks for recurring templates.
 * Basic idempotency: compare expected next occurrence with lastGeneratedAt.
 */
@Component
@RequiredArgsConstructor
public class RecurringTaskScheduler {

    private final RecurringTaskRepository recurringRepo;
    private final TaskRepository taskRepository;

    @Scheduled(cron = "0 0/5 * * * *") // every 5 minutes for dev/test (adjust for production)
    @Transactional
    public void generateRecurringTasks() {
        List<RecurringTask> all = recurringRepo.findAll();
        LocalDate today = LocalDate.now(ZoneId.systemDefault());

        for (RecurringTask r : all) {
            if (r.getRecurringStatus() != RecurringStatus.ACTIVE) continue;
            // compute next run date relative to lastGeneratedAt or startDate
            LocalDate lastRunDate = (r.getLastGeneratedAt() == null) ?
                    r.getStartDate() : LocalDate.ofInstant(r.getLastGeneratedAt(), ZoneId.systemDefault());

            LocalDate next = computeNextRunDate(r, lastRunDate);
            if (next == null) continue;

            // If next <= today and not already generated at that date -> generate
            if (!next.isAfter(today)) {
                // create task (minimal fields)
                Task t = Task.builder()
                        .title(r.getTitle())
                        .projectId(r.getProjectId())
                        .startDate(next)
                        .dueDate(r.getDueDate())
                        .noDueDate(r.isNoDueDate())
                        .statusEnum(r.isRepeatFlag() ? "WAITING" : "INCOMPLETE")
                        .assignedEmployeeIds(r.getAssignedEmployeeIds())
                        .description(r.getDescription())
                        .milestoneId(r.getMilestoneId())
                        .priority(r.getPriority())
                        .createdBy(r.getCreatedBy())
                        .build();
                taskRepository.save(t);

                // update lastGeneratedAt to represent this run date
                r.setLastGeneratedAt(Instant.now());
                // decrement cycle if present (>0)
                if (r.getCycle() != null && r.getCycle() > 0) {
                    r.setCycle(r.getCycle() - 1);
                    if (r.getCycle() == 0) {
                        r.setRecurringStatus(RecurringStatus.INACTIVE);
                    }
                }
                recurringRepo.save(r);
            }
        }
    }

    private LocalDate computeNextRunDate(RecurringTask r, LocalDate from) {
        if (!r.isRepeatFlag()) {
            // non-repeating: only run if startDate equals from and lastGeneratedAt is null
            if (r.getLastGeneratedAt() == null && r.getStartDate() != null) return r.getStartDate();
            return null;
        }
        if (r.getRepeatEvery() == null || r.getRepeatUnit() == null) return null;

        int every = r.getRepeatEvery();
        switch (r.getRepeatUnit()) {
            case DAY:
                return from.plusDays(every);
            case WEEK:
                return from.plusWeeks(every);
            case MONTH:
                return from.plusMonths(every);
            case YEAR:
                return from.plusYears(every);
            default:
                return null;
        }
    }
}
