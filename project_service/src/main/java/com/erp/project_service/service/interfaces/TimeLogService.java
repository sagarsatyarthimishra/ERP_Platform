package com.erp.project_service.service.interfaces;

import com.erp.project_service.dto.timesheet.TimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.TimeLogDto;

import java.util.List;

public interface TimeLogService {
    TimeLogDto create(TimeLogCreateRequest req, String actor);
    TimeLogDto update(Long id, TimeLogCreateRequest req, String actor);
    void delete(Long id, String actor);
    List<TimeLogDto> listByEmployee(String employeeId);
    Long sumDurationMinutesByProject(Long projectId);
    List<TimeLogDto> listAll();

    List<TimeLogDto> listByProject(Long projectId, String actor);
}
