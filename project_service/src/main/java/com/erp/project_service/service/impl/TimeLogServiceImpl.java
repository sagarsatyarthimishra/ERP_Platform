package com.erp.project_service.service.impl;

import com.erp.project_service.dto.timesheet.TimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.TimeLogDto;
import com.erp.project_service.entity.TimeLog;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.TimeLogMapper;
import com.erp.project_service.repository.TimeLogRepository;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.interfaces.TimeLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TimeLogServiceImpl implements TimeLogService {

    private final TimeLogRepository repo;
    private final ProjectActivityService activityService;

    @Override
    @Transactional
    public TimeLogDto create(TimeLogCreateRequest req, String actor) {
        TimeLog t = TimeLogMapper.toEntity(req);
        t.setCreatedBy(actor);
        computeDuration(t);
        TimeLog saved = repo.save(t);
        activityService.record(t.getProjectId(), actor, "TIMELOG_CREATED", String.valueOf(saved.getId()));
        return TimeLogMapper.toDto(saved);
    }

    @Override
    @Transactional
    public TimeLogDto update(Long id, TimeLogCreateRequest req, String actor) {
        TimeLog t = repo.findById(id).orElseThrow(() -> new NotFoundException("TimeLog not found"));
        // apply updates
        if (req.getProjectId() != null) t.setProjectId(req.getProjectId());
        if (req.getTaskId() != null) t.setTaskId(req.getTaskId());
        if (req.getStartDate() != null) t.setStartDate(req.getStartDate());
        if (req.getStartTime() != null) t.setStartTime(req.getStartTime());
        if (req.getEndDate() != null) t.setEndDate(req.getEndDate());
        if (req.getEndTime() != null) t.setEndTime(req.getEndTime());
        if (req.getMemo() != null) t.setMemo(req.getMemo());
        t.setUpdatedBy(actor);
        computeDuration(t);
        TimeLog saved = repo.save(t);
        activityService.record(t.getProjectId(), actor, "TIMELOG_UPDATED", String.valueOf(saved.getId()));
        return TimeLogMapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(Long id, String actor) {
        TimeLog t = repo.findById(id).orElseThrow(() -> new NotFoundException("TimeLog not found"));
        repo.deleteById(id);
        activityService.record(t.getProjectId(), actor, "TIMELOG_DELETED", String.valueOf(id));
    }

    @Override
    public List<TimeLogDto> listByEmployee(String employeeId) {
        return repo.findByEmployeeId(employeeId).stream().map(TimeLogMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public Long sumDurationMinutesByProject(Long projectId) {
        Long s = repo.sumDurationMinutesByProjectId(projectId);
        return s == null ? 0L : s;
    }

    private void computeDuration(TimeLog t) {
        if (t.getStartDate() != null && t.getEndDate() != null && t.getStartTime() != null && t.getEndTime() != null) {
            try {
                LocalDate sd = t.getStartDate();
                LocalDate ed = t.getEndDate();
                LocalTime st = t.getStartTime();
                LocalTime et = t.getEndTime();
                long minutes = Duration.between(sd.atTime(st), ed.atTime(et)).toMinutes();
                t.setDurationMinutes(Math.max(0L, minutes));
            } catch (Exception ex) {
                t.setDurationMinutes(0L);
            }
        } else {
            t.setDurationMinutes(0L);
        }
    }
}
