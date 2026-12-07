package com.plusoneclub.dto;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * 活動摘要回應 DTO，對應 OpenAPI ActivitySummary。
 * 嚴禁包含 hostCode。
 */
public record ActivitySummaryResponse(
        UUID id,
        String title,
        ActivityCategory category,
        String description,
        String hostName,
        Integer maxCapacity,
        Instant deadline,
        ActivityStatus status,
        int currentCount,
        int imageCount,
        UUID templateId,
        Instant createdAt,
        Instant updatedAt
) {

    public static ActivitySummaryResponse from(Activity activity, int currentCount, int imageCount) {
        return new ActivitySummaryResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getCategory(),
                activity.getDescription(),
                activity.getHostName(),
                activity.getMaxCapacity(),
                activity.getDeadline(),
                activity.getStatus(),
                currentCount,
                imageCount,
                activity.getTemplateId(),
                activity.getCreatedAt(),
                activity.getUpdatedAt()
        );
    }
}
