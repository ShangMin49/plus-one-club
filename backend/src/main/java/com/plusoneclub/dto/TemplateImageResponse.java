package com.plusoneclub.dto;

import com.plusoneclub.model.TemplateImage;

import java.time.Instant;
import java.util.UUID;

/**
 * 團購範本預設菜單圖片回應 DTO，對應 OpenAPI TemplateImage。
 * 嚴禁包含 storageFilename。
 */
public record TemplateImageResponse(
        UUID id,
        UUID templateId,
        String originalFilename,
        String contentType,
        long fileSize,
        int displayOrder,
        String url,
        Instant createdAt
) {

    public static TemplateImageResponse from(TemplateImage image) {
        UUID templateId = image.getTemplate().getId();
        UUID imageId = image.getId();
        return new TemplateImageResponse(
                imageId,
                templateId,
                image.getOriginalFilename(),
                image.getContentType(),
                image.getFileSize(),
                image.getDisplayOrder(),
                "/api/templates/" + templateId + "/images/" + imageId,
                image.getCreatedAt()
        );
    }
}
