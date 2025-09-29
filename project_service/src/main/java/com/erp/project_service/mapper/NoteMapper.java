package com.erp.project_service.mapper;

import com.erp.project_service.dto.note.TaskNoteDto;
import com.erp.project_service.entity.TaskNote;

public final class NoteMapper {
    private NoteMapper() {}

    public static TaskNoteDto toDto(TaskNote e) {
        if (e == null) return null;
        TaskNoteDto d = new TaskNoteDto();
        d.setId(e.getId());
        d.setTaskId(e.getTaskId());
        d.setTitle(e.getTitle());
        d.setContent(e.getContent());
        d.setIsPublic(e.getIsPublic());
        d.setOwnerEmployeeId(e.getOwnerEmployeeId());
        d.setCreatedBy(e.getCreatedBy());
        d.setCreatedAt(e.getCreatedAt());
        return d;
    }
}
