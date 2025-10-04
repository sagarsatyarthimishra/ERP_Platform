package com.erp.project_service.service.interfaces;

import com.erp.project_service.dto.timesheet.WeeklyTimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogDto;

import java.util.List;

public interface WeeklyTimeLogService {
    WeeklyTimeLogDto createOrUpdateWeekly(WeeklyTimeLogCreateRequest req, String actor);
    WeeklyTimeLogDto getByEmployeeAndWeek(String employeeId, java.time.LocalDate weekStartDate);
    List<WeeklyTimeLogDto> getByEmployeeAndWeekAll(String me);
}
