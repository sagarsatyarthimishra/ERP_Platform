package com.erp.project_service.service.impl;

import com.erp.project_service.dto.task.TaskStageDto;
import com.erp.project_service.entity.TaskStage;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.TaskStageMapper;
import com.erp.project_service.repository.TaskStageRepository;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import com.erp.project_service.service.interfaces.TaskStageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskStageServiceImpl implements TaskStageService {

    private final TaskStageRepository repo;
    private final ProjectActivityService activityService;

    @Override
    @Transactional
    public TaskStageDto create(TaskStageDto dto, String createdBy) {
        TaskStage e = TaskStage.builder()
                .name(dto.getName())
                .position(dto.getPosition())
                .labelColor(dto.getLabelColor())
                .projectId(dto.getProjectId())
                .createdBy(createdBy)
                .build();
        TaskStage saved = repo.save(e);
        activityService.record(dto.getProjectId(), createdBy, "TASKSTAGE_CREATED", String.valueOf(saved.getId()));
        return TaskStageMapper.toDto(saved);
    }

    @Override
    @Transactional
    public TaskStageDto update(Long id, TaskStageDto dto, String updatedBy) {
        TaskStage e = repo.findById(id).orElseThrow(() -> new NotFoundException("TaskStage not found"));
        e.setName(dto.getName() != null ? dto.getName() : e.getName());
        e.setLabelColor(dto.getLabelColor() != null ? dto.getLabelColor() : e.getLabelColor());
        e.setPosition(dto.getPosition() != null ? dto.getPosition() : e.getPosition());
        e.setUpdatedBy(updatedBy);
        TaskStage saved = repo.save(e);
        activityService.record(e.getProjectId(), updatedBy, "TASKSTAGE_UPDATED", String.valueOf(saved.getId()));
        return TaskStageMapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(Long id, String deletedBy) {
        TaskStage e = repo.findById(id).orElseThrow(() -> new NotFoundException("TaskStage not found"));
        repo.deleteById(id);
        activityService.record(e.getProjectId(), deletedBy, "TASKSTAGE_DELETED", String.valueOf(id));
    }

    @Override
    public List<TaskStageDto> listForProject(Long projectId) {
        return repo.findByProjectIdOrderByPosition(projectId).stream().map(TaskStageMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public List<TaskStageDto> getAll(){
        return repo.findAll().stream().map(TaskStageMapper::toDto).collect(Collectors.toList());
    }
}
