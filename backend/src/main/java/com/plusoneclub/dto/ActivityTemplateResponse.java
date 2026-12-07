package com.plusoneclub.dto;

import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 團購範本回應 DTO，對應 OpenAPI ActivityTemplate。
 * 嚴禁包含 manageCode 與 storageFilename。
 */
public record ActivityTemplateResponse(
        UUID id,
        String name,
        String title,
        ActivityCategory category,
        String description,
        Integer defaultMaxCapacity,
        UUID activeActivityId,
        List<TemplateImageResponse> images,
        Instant createdAt,
        Instant updatedAt
) {

    public static ActivityTemplateResponse from(
            ActivityTemplate template,
            UUID activeActivityId,
            List<TemplateImageResponse> images) {
        return new ActivityTemplateResponse(
                template.getId(),
                template.getName(),
                template.getTitle(),
                template.getCategory(),
                template.getDescription(),
                template.getDefaultMaxCapacity(),
                activeActivityId,
                images,
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
    }
}
