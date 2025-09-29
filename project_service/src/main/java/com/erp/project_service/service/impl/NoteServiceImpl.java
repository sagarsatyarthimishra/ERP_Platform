package com.erp.project_service.service.impl;

import com.erp.project_service.dto.note.TaskNoteCreateRequest;
import com.erp.project_service.dto.note.TaskNoteDto;
import com.erp.project_service.entity.ProjectNote;
import com.erp.project_service.entity.TaskNote;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.NoteMapper;
import com.erp.project_service.repository.ProjectNoteRepository;
import com.erp.project_service.repository.TaskNoteRepository;
import com.erp.project_service.service.interfaces.NoteService;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoteServiceImpl implements NoteService {

    private final TaskNoteRepository taskNoteRepo;
    private final ProjectNoteRepository projectNoteRepo;
    private final ProjectActivityService activityService;

    @Override
    @Transactional
    public TaskNoteDto createTaskNote(TaskNoteCreateRequest req, String createdBy) {
        TaskNote n = TaskNote.builder()
                .taskId(req.getTaskId())
                .title(req.getTitle())
                .content(req.getContent())
                .isPublic(req.getIsPublic() != null ? req.getIsPublic() : true)
                .ownerEmployeeId(createdBy)
                .createdBy(createdBy)
                .build();
        TaskNote saved = taskNoteRepo.save(n);
        activityService.record(null, createdBy, "TASK_NOTE_CREATED", String.valueOf(saved.getId()));
        return NoteMapper.toDto(saved);
    }

    @Override
    public List<TaskNoteDto> listTaskNotes(Long taskId, String requesterId) {
        // return public notes + private notes owned by requester + admin sees all
        boolean isAdmin = com.erp.project_service.security.SecurityUtils.isAdmin();
        List<TaskNote> all = taskNoteRepo.findByTaskId(taskId);
        return all.stream()
                .filter(n -> n.getIsPublic() || isAdmin || requesterId.equals(n.getOwnerEmployeeId()))
                .map(NoteMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteTaskNote(Long noteId, String actor) {
        TaskNote n = taskNoteRepo.findById(noteId).orElseThrow(() -> new NotFoundException("Note not found"));
        taskNoteRepo.deleteById(noteId);
        activityService.record(null, actor, "TASK_NOTE_DELETED", String.valueOf(noteId));
    }

    // Project notes reuse the same DTOs for simplicity
    @Override
    @Transactional
    public TaskNoteDto createProjectNote(Long projectId, TaskNoteCreateRequest req, String createdBy) {
        ProjectNote n = ProjectNote.builder()
                .projectId(projectId)
                .title(req.getTitle())
                .content(req.getContent())
                .isPublic(req.getIsPublic() != null ? req.getIsPublic() : true)
                .ownerEmployeeId(createdBy)
                .createdBy(createdBy)
                .build();
        ProjectNote saved = projectNoteRepo.save(n);
        activityService.record(projectId, createdBy, "PROJECT_NOTE_CREATED", String.valueOf(saved.getId()));
        // map to TaskNoteDto for reuse
        TaskNoteDto out = new TaskNoteDto();
        out.setId(saved.getId());
        out.setTitle(saved.getTitle());
        out.setContent(saved.getContent());
        out.setIsPublic(saved.getIsPublic());
        out.setOwnerEmployeeId(saved.getOwnerEmployeeId());
        out.setCreatedAt(saved.getCreatedAt());
        out.setCreatedBy(saved.getCreatedBy());
        return out;
    }

    @Override
    public List<TaskNoteDto> listProjectNotes(Long projectId, String requesterId) {
        boolean isAdmin = com.erp.project_service.security.SecurityUtils.isAdmin();
        List<ProjectNote> all = projectNoteRepo.findByProjectId(projectId);
        return all.stream()
                .filter(n -> n.getIsPublic() || isAdmin || requesterId.equals(n.getOwnerEmployeeId()))
                .map(n -> {
                    TaskNoteDto d = new TaskNoteDto();
                    d.setId(n.getId());
                    d.setTitle(n.getTitle());
                    d.setContent(n.getContent());
                    d.setIsPublic(n.getIsPublic());
                    d.setOwnerEmployeeId(n.getOwnerEmployeeId());
                    d.setCreatedAt(n.getCreatedAt());
                    d.setCreatedBy(n.getCreatedBy());
                    return d;
                }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteProjectNote(Long noteId, String actor) {
        ProjectNote n = projectNoteRepo.findById(noteId).orElseThrow(() -> new NotFoundException("Note not found"));
        projectNoteRepo.deleteById(noteId);
        activityService.record(n.getProjectId(), actor, "PROJECT_NOTE_DELETED", String.valueOf(noteId));
    }
}
