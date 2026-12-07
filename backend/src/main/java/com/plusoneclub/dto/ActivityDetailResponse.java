package com.plusoneclub.dto;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 活動詳情回應 DTO，對應 OpenAPI ActivityDetail。
 * 嚴禁包含 hostCode 與 cancelCode。
 */
public record ActivityDetailResponse(
        UUID id,
        String title,
        ActivityCategory category,
        String description,
        String hostName,
        Integer maxCapacity,
        Instant deadline,
        ActivityStatus status,
        int currentCount,
        Instant createdAt,
        Instant updatedAt,
        int confirmedCount,
        List<RegistrationResponse> registrations
) {

    public static ActivityDetailResponse from(
            Activity activity,
            int currentCount,
            int confirmedCount,
            List<RegistrationResponse> registrations) {
        return new ActivityDetailResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getCategory(),
                activity.getDescription(),
                activity.getHostName(),
                activity.getMaxCapacity(),
                activity.getDeadline(),
                activity.getStatus(),
                currentCount,
                activity.getCreatedAt(),
                activity.getUpdatedAt(),
                confirmedCount,
                registrations
        );
    }
}
