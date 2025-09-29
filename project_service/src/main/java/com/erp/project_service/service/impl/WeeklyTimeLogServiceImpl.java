package com.erp.project_service.service.impl;

import com.erp.project_service.dto.timesheet.WeeklyTimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogDto;
import com.erp.project_service.entity.WeeklyTimeLog;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.WeeklyTimeLogMapper;
import com.erp.project_service.repository.WeeklyTimeLogRepository;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.interfaces.WeeklyTimeLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class WeeklyTimeLogServiceImpl implements WeeklyTimeLogService {

    private final WeeklyTimeLogRepository repo;
    private final ProjectActivityService activityService;

    @Override
    @Transactional
    public WeeklyTimeLogDto createOrUpdateWeekly(WeeklyTimeLogCreateRequest req, String actor) {
        LocalDate weekStart = req.getWeekStartDate();
        WeeklyTimeLog existing = repo.findByEmployeeIdAndWeekStartDate(req.getEmployeeId(), weekStart).orElse(null);
        WeeklyTimeLog entity = WeeklyTimeLogMapper.toEntity(req);
        entity.setUpdatedBy(actor);
        if (existing == null) {
            entity.setCreatedBy(actor);
            WeeklyTimeLog saved = repo.save(entity);
            activityService.record(entity.getProjectId(), actor, "WEEKLY_TIMELOG_CREATED", String.valueOf(saved.getId()));
            return WeeklyTimeLogMapper.toDto(saved);
        } else {
            // update fields
            existing.setDay1Hours(entity.getDay1Hours());
            existing.setDay2Hours(entity.getDay2Hours());
            existing.setDay3Hours(entity.getDay3Hours());
            existing.setDay4Hours(entity.getDay4Hours());
            existing.setDay5Hours(entity.getDay5Hours());
            existing.setDay6Hours(entity.getDay6Hours());
            existing.setDay7Hours(entity.getDay7Hours());
            existing.setTotalHours(entity.getTotalHours());
            existing.setUpdatedBy(actor);
            WeeklyTimeLog saved = repo.save(existing);
            activityService.record(existing.getProjectId(), actor, "WEEKLY_TIMELOG_UPDATED", String.valueOf(saved.getId()));
            return WeeklyTimeLogMapper.toDto(saved);
        }
    }

    @Override
    public WeeklyTimeLogDto getByEmployeeAndWeek(String employeeId, LocalDate weekStartDate) {
        WeeklyTimeLog w = repo.findByEmployeeIdAndWeekStartDate(employeeId, weekStartDate).orElseThrow(() -> new NotFoundException("Weekly log not found"));
        return WeeklyTimeLogMapper.toDto(w);
    }
}
