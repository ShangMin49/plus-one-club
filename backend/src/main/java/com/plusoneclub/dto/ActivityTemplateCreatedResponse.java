package com.plusoneclub.dto;

import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 團購範本建立成功回應 DTO，對應 OpenAPI ActivityTemplateCreatedResponse。
 * OPEN 模式建立時回傳一次性 manageCode；ADMIN_ONLY 模式為 null。
 */
public record ActivityTemplateCreatedResponse(
        UUID id,
        String name,
        String title,
        ActivityCategory category,
        String description,
        Integer defaultMaxCapacity,
        UUID activeActivityId,
        List<TemplateImageResponse> images,
        Instant createdAt,
        Instant updatedAt,
        String manageCode
) {

    public static ActivityTemplateCreatedResponse from(ActivityTemplate template, String exposedManageCode) {
        return new ActivityTemplateCreatedResponse(
                template.getId(),
                template.getName(),
                template.getTitle(),
                template.getCategory(),
                template.getDescription(),
                template.getDefaultMaxCapacity(),
                null,
                List.of(),
                template.getCreatedAt(),
                template.getUpdatedAt(),
                exposedManageCode
        );
    }
}
