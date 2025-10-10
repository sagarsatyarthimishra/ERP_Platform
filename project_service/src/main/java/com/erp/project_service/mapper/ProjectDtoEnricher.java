// service/ProjectDtoEnricher.java
package com.erp.project_service.mapper;

import com.erp.project_service.dto.project.ProjectDto;
import com.erp.project_service.entity.ProjectUserState;
import com.erp.project_service.repository.ProjectUserStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ProjectDtoEnricher {
    private final ProjectUserStateRepository stateRepo;

    public ProjectDto enrichOne(ProjectDto dto, String userId) {
        if (dto == null || dto.getId() == null) return dto;
        return enrichMany(Collections.singletonList(dto), userId).get(0);
    }

    public List<ProjectDto> enrichMany(List<ProjectDto> dtos, String userId) {
        if (dtos == null || dtos.isEmpty()) return dtos;
        List<Long> ids = dtos.stream().map(ProjectDto::getId).filter(Objects::nonNull).toList();
        Map<Long, ProjectUserState> byProject = stateRepo
                .findByUserIdAndProjectIdIn(userId, ids)
                .stream().collect(Collectors.toMap(ProjectUserState::getProjectId, Function.identity()));

        for (ProjectDto d : dtos) {
            ProjectUserState s = byProject.get(d.getId());
            if (s != null) {
                d.setPinned(s.getPinnedAt() != null);
                d.setPinnedAt(s.getPinnedAt());
                d.setArchived(s.getArchivedAt() != null);
                d.setArchivedAt(s.getArchivedAt());
            } else {
                d.setPinned(false);
                d.setPinnedAt(null);
                d.setArchived(false);
                d.setArchivedAt(null);
            }
        }
        return dtos;
    }
}
