package com.erp.project_service.service.interfaces;

import com.erp.project_service.dto.timesheet.WeeklyTimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogDto;

public interface WeeklyTimeLogService {
    WeeklyTimeLogDto createOrUpdateWeekly(WeeklyTimeLogCreateRequest req, String actor);
    WeeklyTimeLogDto getByEmployeeAndWeek(String employeeId, java.time.LocalDate weekStartDate);
}
