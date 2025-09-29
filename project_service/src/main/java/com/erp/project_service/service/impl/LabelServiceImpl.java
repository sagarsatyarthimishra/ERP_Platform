package com.erp.project_service.service.impl;

import com.erp.project_service.dto.task.LabelDto;
import com.erp.project_service.entity.Label;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.LabelMapper;
import com.erp.project_service.repository.LabelRepository;
import com.erp.project_service.service.interfaces.LabelService;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LabelServiceImpl implements LabelService {

    private final LabelRepository repo;
    private final ProjectActivityService activityService;

    @Override
    @Transactional
    public LabelDto create(LabelDto dto, String createdBy) {
        Label e = Label.builder()
                .name(dto.getName())
                .colorCode(dto.getColorCode())
                .projectId(dto.getProjectId())
                .description(dto.getDescription())
                .createdBy(createdBy)
                .build();
        Label saved = repo.save(e);
        activityService.record(e.getProjectId(), createdBy, "LABEL_CREATED", String.valueOf(saved.getId()));
        return LabelMapper.toDto(saved);
    }

    @Override
    @Transactional
    public LabelDto update(Long id, LabelDto dto, String updatedBy) {
        Label e = repo.findById(id).orElseThrow(() -> new NotFoundException("Label not found"));
        e.setName(dto.getName() != null ? dto.getName() : e.getName());
        e.setColorCode(dto.getColorCode() != null ? dto.getColorCode() : e.getColorCode());
        e.setDescription(dto.getDescription() != null ? dto.getDescription() : e.getDescription());
        e.setUpdatedBy(updatedBy);
        Label saved = repo.save(e);
        activityService.record(e.getProjectId(), updatedBy, "LABEL_UPDATED", String.valueOf(saved.getId()));
        return LabelMapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(Long id, String deletedBy) {
        Label e = repo.findById(id).orElseThrow(() -> new NotFoundException("Label not found"));
        repo.deleteById(id);
        activityService.record(e.getProjectId(), deletedBy, "LABEL_DELETED", String.valueOf(id));
    }

    @Override
    public List<LabelDto> listByProject(Long projectId) {
        return repo.findByProjectId(projectId).stream().map(LabelMapper::toDto).collect(Collectors.toList());
    }
}
