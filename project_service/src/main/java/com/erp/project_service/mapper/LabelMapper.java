package com.erp.project_service.mapper;

import com.erp.project_service.dto.task.LabelDto;
import com.erp.project_service.entity.Label;

public final class LabelMapper {
    private LabelMapper() {}

    public static LabelDto toDto(Label e) {
        if (e == null) return null;
        LabelDto d = new LabelDto();
        d.setId(e.getId());
        d.setName(e.getName());
        d.setColorCode(e.getColorCode());
        d.setProjectId(e.getProjectId());
        d.setDescription(e.getDescription());
        d.setCreatedBy(e.getCreatedBy());
        return d;
    }
}
