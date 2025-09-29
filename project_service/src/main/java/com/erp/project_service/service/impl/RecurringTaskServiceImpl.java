package com.erp.project_service.service.impl;

import com.erp.project_service.dto.recurring.RecurringTaskCreateRequest;
import com.erp.project_service.dto.recurring.RecurringTaskDto;
import com.erp.project_service.entity.RecurringTask;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.RecurringTaskMapper;
import com.erp.project_service.repository.RecurringTaskRepository;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.interfaces.RecurringTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecurringTaskServiceImpl implements RecurringTaskService {

    private final RecurringTaskRepository repo;
    private final ProjectActivityService activityService;

    @Override
    @Transactional
    public RecurringTaskDto create(RecurringTaskCreateRequest req, String createdBy) {
        RecurringTask r = RecurringTaskMapper.toEntity(req);
        r.setCreatedBy(createdBy);
        RecurringTask saved = repo.save(r);
        activityService.record(r.getProjectId(), createdBy, "RECURRING_TASK_CREATED", String.valueOf(saved.getId()));
        return RecurringTaskMapper.toDto(saved);
    }

    @Override
    public RecurringTaskDto get(Long id, String requesterId) {
        RecurringTask r = repo.findById(id).orElseThrow(() -> new NotFoundException("Recurring task not found"));
        return RecurringTaskMapper.toDto(r);
    }

    @Override
    @Transactional
    public RecurringTaskDto update(Long id, RecurringTaskCreateRequest req, String updatedBy) {
        RecurringTask r = repo.findById(id).orElseThrow(() -> new NotFoundException("Recurring task not found"));
        // basic apply - override many fields
        r.setTitle(req.getTitle() != null ? req.getTitle() : r.getTitle());
        r.setRepeatFlag(req.getRepeatFlag() != null ? req.getRepeatFlag() : r.isRepeatFlag());
        r.setRepeatEvery(req.getRepeatEvery() != null ? req.getRepeatEvery() : r.getRepeatEvery());
        if (req.getRepeatUnit() != null) r.setRepeatUnit(com.erp.project_service.entity.RepeatUnit.valueOf(req.getRepeatUnit()));
        r.setCycle(req.getCycle() != null ? req.getCycle() : r.getCycle());
        r.setUpdatedBy(updatedBy);
        RecurringTask saved = repo.save(r);
        activityService.record(r.getProjectId(), updatedBy, "RECURRING_TASK_UPDATED", String.valueOf(saved.getId()));
        return RecurringTaskMapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(Long id, String deletedBy) {
        RecurringTask r = repo.findById(id).orElseThrow(() -> new NotFoundException("Recurring task not found"));
        repo.deleteById(id);
        activityService.record(r.getProjectId(), deletedBy, "RECURRING_TASK_DELETED", String.valueOf(id));
    }

    @Override
    public List<RecurringTaskDto> listByProject(Long projectId) {
        return repo.findByProjectId(projectId).stream().map(RecurringTaskMapper::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RecurringTaskDto changeStatus(Long id, String newStatus, String actor) {
        RecurringTask r = repo.findById(id).orElseThrow(() -> new NotFoundException("Recurring task not found"));
        r.setRecurringStatus(com.erp.project_service.entity.RecurringStatus.valueOf(newStatus));
        r.setUpdatedBy(actor);
        RecurringTask saved = repo.save(r);
        activityService.record(r.getProjectId(), actor, "RECURRING_TASK_STATUS_CHANGED", newStatus);
        return RecurringTaskMapper.toDto(saved);
    }

    // TODO: scheduling logic implemented in separate component
}
