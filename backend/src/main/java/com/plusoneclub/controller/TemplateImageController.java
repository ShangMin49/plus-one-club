package com.plusoneclub.controller;

import com.plusoneclub.dto.TemplateImageResponse;
import com.plusoneclub.service.ActivityImageService;
import com.plusoneclub.service.TemplateImageService;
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
 * 團購範本預設菜單圖片 REST API 控制器。
 */
@RestController
@RequestMapping("/api/templates/{templateId}/images")
public class TemplateImageController {

    private final TemplateImageService templateImageService;

    public TemplateImageController(TemplateImageService templateImageService) {
        this.templateImageService = templateImageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<TemplateImageResponse>> uploadImages(
            @PathVariable UUID templateId,
            @RequestHeader(value = "X-Admin-Code", required = false) String adminCode,
            @RequestHeader(value = "X-Template-Code", required = false) String templateCode,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(templateImageService.uploadImages(templateId, adminCode, templateCode, files));
    }

    @GetMapping("/{imageId}")
    public ResponseEntity<Resource> getImage(
            @PathVariable UUID templateId,
            @PathVariable UUID imageId) {
        ActivityImageService.ImageContent content = templateImageService.getImageContent(templateId, imageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .contentLength(content.fileSize())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(content.resource());
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> deleteImage(
            @PathVariable UUID templateId,
            @PathVariable UUID imageId,
            @RequestHeader(value = "X-Admin-Code", required = false) String adminCode,
            @RequestHeader(value = "X-Template-Code", required = false) String templateCode) {
        templateImageService.deleteImage(templateId, imageId, adminCode, templateCode);
        return ResponseEntity.noContent().build();
    }
}
