package com.plusoneclub.controller;

import com.plusoneclub.dto.ActivityImageResponse;
import com.plusoneclub.service.ActivityImageService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 活動菜單圖片 REST API 控制器。
 */
@RestController
@RequestMapping("/api/activities/{activityId}/images")
public class ActivityImageController {

    private final ActivityImageService activityImageService;

    public ActivityImageController(ActivityImageService activityImageService) {
        this.activityImageService = activityImageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ActivityImageResponse>> uploadImages(
            @PathVariable UUID activityId,
            @RequestHeader(value = "X-Host-Code", required = false) String hostCode,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(activityImageService.uploadImages(activityId, hostCode, files));
    }

    @GetMapping("/{imageId}")
    public ResponseEntity<Resource> getImage(
            @PathVariable UUID activityId,
            @PathVariable UUID imageId) {
        ActivityImageService.ImageContent content = activityImageService.getImageContent(activityId, imageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .contentLength(content.fileSize())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(content.resource());
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> deleteImage(
            @PathVariable UUID activityId,
            @PathVariable UUID imageId,
            @RequestHeader(value = "X-Host-Code", required = false) String hostCode) {
        activityImageService.deleteImage(activityId, imageId, hostCode);
        return ResponseEntity.noContent().build();
    }
}
