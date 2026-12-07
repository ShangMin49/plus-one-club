package com.plusoneclub.dto;

import com.plusoneclub.model.ActivityImage;

import java.time.Instant;
import java.util.UUID;

/**
 * 活動菜單圖片回應 DTO，對應 OpenAPI ActivityImage。
 * 嚴禁包含 storageFilename。
 */
public record ActivityImageResponse(
        UUID id,
        UUID activityId,
        String originalFilename,
        String contentType,
        long fileSize,
        int displayOrder,
        String url,
        Instant createdAt
) {

    public static ActivityImageResponse from(ActivityImage image) {
        UUID activityId = image.getActivity().getId();
        UUID imageId = image.getId();
        return new ActivityImageResponse(
                imageId,
                activityId,
                image.getOriginalFilename(),
                image.getContentType(),
                image.getFileSize(),
                image.getDisplayOrder(),
                "/api/activities/" + activityId + "/images/" + imageId,
                image.getCreatedAt()
        );
    }
}
