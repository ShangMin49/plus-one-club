package com.plusoneclub.dto;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * 活動建立成功回應 DTO，對應 OpenAPI ActivityCreatedResponse。
 * 僅於建立成功時一次性回傳 hostCode。
 */
public record ActivityCreatedResponse(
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
        Instant updatedAt,
        String hostCode
) {

    public static ActivityCreatedResponse from(Activity activity, int imageCount) {
        return new ActivityCreatedResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getCategory(),
                activity.getDescription(),
                activity.getHostName(),
                activity.getMaxCapacity(),
                activity.getDeadline(),
                activity.getStatus(),
                0,
                imageCount,
                activity.getTemplateId(),
                activity.getCreatedAt(),
                activity.getUpdatedAt(),
                activity.getHostCode()
        );
    }
}
