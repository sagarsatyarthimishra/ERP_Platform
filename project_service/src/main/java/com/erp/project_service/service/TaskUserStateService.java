package com.erp.project_service.service;

import com.erp.project_service.entity.Task;
import com.erp.project_service.entity.TaskUserState;
import com.erp.project_service.repository.TaskRepository;
import com.erp.project_service.repository.TaskUserStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskUserStateService {
    private final TaskUserStateRepository repo;
    private final TaskRepository taskRepo;

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private Task ensureVisible(Long taskId, String actor, boolean admin) {
        Task t = taskRepo.findById(taskId).orElseThrow(() -> new IllegalArgumentException("Task not found"));
        if (!admin) {
            // employee must be assigned to this task OR at least to the project (keeping it strict to task)
            boolean assigned = taskRepo.isEmployeeAssignedToTask(actor, taskId);
            if (!assigned) throw new IllegalArgumentException("Not allowed");
        }
        return t;
    }

    private TaskUserState getOrCreate(Long taskId, String userId) {
        return repo.findByTaskIdAndUserId(taskId, userId)
                .orElse(TaskUserState.builder().taskId(taskId).userId(userId).build());
    }

    public void pin(Long taskId, String actor, Authentication auth) {
        ensureVisible(taskId, actor, isAdmin(auth));
        TaskUserState s = getOrCreate(taskId, actor);
        if (s.getPinnedAt() == null) s.setPinnedAt(Instant.now());
        repo.save(s);
    }

    public void unpin(Long taskId, String actor, Authentication auth) {
        ensureVisible(taskId, actor, isAdmin(auth));
        TaskUserState s = getOrCreate(taskId, actor);
        if (s.getPinnedAt() != null) s.setPinnedAt(null);
        repo.save(s);
    }

    public List<TaskUserState> listPinned(String actor) {
        return repo.findByUserIdAndPinnedAtNotNullOrderByPinnedAtDesc(actor);
    }
}
