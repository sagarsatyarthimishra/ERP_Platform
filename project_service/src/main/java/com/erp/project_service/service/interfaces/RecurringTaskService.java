package com.erp.project_service.service.interfaces;

import com.erp.project_service.dto.recurring.RecurringTaskCreateRequest;
import com.erp.project_service.dto.recurring.RecurringTaskDto;

import java.util.List;

public interface RecurringTaskService {
    RecurringTaskDto create(RecurringTaskCreateRequest req, String createdBy);
    RecurringTaskDto get(Long id, String requesterId);
    RecurringTaskDto update(Long id, RecurringTaskCreateRequest req, String updatedBy);
    void delete(Long id, String deletedBy);
    List<RecurringTaskDto> listByProject(Long projectId);
    RecurringTaskDto changeStatus(Long id, String newStatus, String actor);
}
