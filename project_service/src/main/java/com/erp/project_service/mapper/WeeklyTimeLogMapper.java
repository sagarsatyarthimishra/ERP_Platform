package com.erp.project_service.mapper;

import com.erp.project_service.dto.timesheet.WeeklyTimeLogCreateRequest;
import com.erp.project_service.dto.timesheet.WeeklyTimeLogDto;
import com.erp.project_service.entity.WeeklyTimeLog;

public final class WeeklyTimeLogMapper {
    private WeeklyTimeLogMapper() {}

    public static WeeklyTimeLog toEntity(WeeklyTimeLogCreateRequest r) {
        if (r == null) return null;
        WeeklyTimeLog w = WeeklyTimeLog.builder()
                .employeeId(r.getEmployeeId()) // This will now be the current user
                .taskId(r.getTaskId())
                .weekStartDate(r.getWeekStartDate())
                .day1Hours(r.getDay1Hours())
                .day2Hours(r.getDay2Hours())
                .day3Hours(r.getDay3Hours())
                .day4Hours(r.getDay4Hours())
                .day5Hours(r.getDay5Hours())
                .day6Hours(r.getDay6Hours())
                .day7Hours(r.getDay7Hours())
                .totalHours(calculateTotalHours(r))
                .build();
        return w;
    }

    public static WeeklyTimeLogDto toDto(WeeklyTimeLog e) {
        if (e == null) return null;
        WeeklyTimeLogDto d = new WeeklyTimeLogDto();
        d.setId(e.getId());
        d.setEmployeeId(e.getEmployeeId());
        d.setTaskId(e.getTaskId());
        d.setWeekStartDate(e.getWeekStartDate());
        d.setDay1Hours(e.getDay1Hours());
        d.setDay2Hours(e.getDay2Hours());
        d.setDay3Hours(e.getDay3Hours());
        d.setDay4Hours(e.getDay4Hours());
        d.setDay5Hours(e.getDay5Hours());
        d.setDay6Hours(e.getDay6Hours());
        d.setDay7Hours(e.getDay7Hours());
        d.setTotalHours(e.getTotalHours());
        d.setCreatedBy(e.getCreatedBy());
        d.setCreatedAt(e.getCreatedAt());
        // Note: employees list will be set separately in service layer
        return d;
    }

    private static Integer calculateTotalHours(WeeklyTimeLogCreateRequest r) {
        return (r.getDay1Hours() == null ? 0 : r.getDay1Hours()) +
                (r.getDay2Hours() == null ? 0 : r.getDay2Hours()) +
                (r.getDay3Hours() == null ? 0 : r.getDay3Hours()) +
                (r.getDay4Hours() == null ? 0 : r.getDay4Hours()) +
                (r.getDay5Hours() == null ? 0 : r.getDay5Hours()) +
                (r.getDay6Hours() == null ? 0 : r.getDay6Hours()) +
                (r.getDay7Hours() == null ? 0 : r.getDay7Hours());
    }
}