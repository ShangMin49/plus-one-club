package com.plusoneclub.service;

import com.plusoneclub.dto.TemplateImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.ActivityTemplate;
import com.plusoneclub.model.TemplateImage;
import com.plusoneclub.repository.ActivityTemplateRepository;
import com.plusoneclub.repository.TemplateImageRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 團購範本預設菜單圖片管理服務。
 */
@Service
public class TemplateImageService {

    private static final Map<String, String> ALLOWED_MIME_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif"
    );

    private final ActivityTemplateRepository templateRepository;
    private final TemplateImageRepository templateImageRepository;
    private final ImageStorageService imageStorageService;
    private final TemplateService templateService;
    private final Clock clock;

    public TemplateImageService(
            ActivityTemplateRepository templateRepository,
            TemplateImageRepository templateImageRepository,
            ImageStorageService imageStorageService,
            TemplateService templateService,
            Clock clock) {
        this.templateRepository = templateRepository;
        this.templateImageRepository = templateImageRepository;
        this.imageStorageService = imageStorageService;
        this.templateService = templateService;
        this.clock = clock;
    }

    /**
     * 上傳 1 至多張範本菜單圖片（JPEG/PNG/WebP/GIF，單張 <= 5MB，單一範本總張數 <= 5 張）。
     */
    @Transactional
    public List<TemplateImageResponse> uploadImages(
            UUID templateId,
            String adminCodeHeader,
            String templateCodeHeader,
            List<MultipartFile> files) {
        ActivityTemplate template = templateRepository.findById(templateId)
                .orElseThrow(ApiException::templateNotFound);

        templateService.verifyModifyPermission(template, adminCodeHeader, templateCodeHeader);

        if (files == null || files.isEmpty()) {
            throw ApiException.invalidImageFile("請至少選擇一張圖片檔案");
        }

        int existingCount = templateImageRepository.countByTemplateId(templateId);
        if (existingCount + files.size() > ActivityImageService.MAX_IMAGES_PER_ACTIVITY) {
            throw ApiException.imageLimitExceeded();
        }

        List<String> normalizedTypes = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                throw ApiException.invalidImageFile("圖片檔案不可為空");
            }
            if (file.getSize() > ActivityImageService.MAX_FILE_SIZE_BYTES) {
                throw ApiException.fileTooLarge();
            }
            String contentType = file.getContentType();
            String normalizedType = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
            if (!ALLOWED_MIME_TYPES.containsKey(normalizedType)) {
                throw ApiException.invalidImageFile("僅支援 JPEG、PNG、WebP、GIF 圖片格式");
            }
            normalizedTypes.add(normalizedType);
        }

        int nextOrder = templateImageRepository.findMaxDisplayOrderByTemplateId(templateId) + 1;
        Instant now = Instant.now(clock);
        List<TemplateImageResponse> responses = new ArrayList<>(files.size());

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            String normalizedType = normalizedTypes.get(i);
            String extension = ALLOWED_MIME_TYPES.get(normalizedType);
            String storageFilename = imageStorageService.store(file, extension);

            TemplateImage entity = new TemplateImage();
            entity.setTemplate(template);
            entity.setOriginalFilename(sanitizeFilename(file.getOriginalFilename(), extension));
            entity.setContentType(normalizedType);
            entity.setFileSize(file.getSize());
            entity.setStorageFilename(storageFilename);
            entity.setDisplayOrder(nextOrder + i);
            entity.setCreatedAt(now);

            TemplateImage saved = templateImageRepository.save(entity);
            responses.add(TemplateImageResponse.from(saved));
        }

        return responses;
    }

    /**
     * 取得指定範本圖片的二進位資源與 Content-Type。
     */
    @Transactional(readOnly = true)
    public ActivityImageService.ImageContent getImageContent(UUID templateId, UUID imageId) {
        TemplateImage image = templateImageRepository.findByIdAndTemplateId(imageId, templateId)
                .orElseThrow(ApiException::imageNotFound);
        Resource resource = imageStorageService.loadAsResource(image.getStorageFilename());
        return new ActivityImageService.ImageContent(resource, image.getContentType(), image.getFileSize());
    }

    /**
     * 刪除指定範本圖片（同步移除資料庫紀錄與磁碟檔案）。
     */
    @Transactional
    public void deleteImage(
            UUID templateId,
            UUID imageId,
            String adminCodeHeader,
            String templateCodeHeader) {
        ActivityTemplate template = templateRepository.findById(templateId)
                .orElseThrow(ApiException::templateNotFound);

        templateService.verifyModifyPermission(template, adminCodeHeader, templateCodeHeader);

        TemplateImage image = templateImageRepository.findByIdAndTemplateId(imageId, templateId)
                .orElseThrow(ApiException::imageNotFound);

        String storageFilename = image.getStorageFilename();
        templateImageRepository.delete(image);
        imageStorageService.delete(storageFilename);
    }

    private String sanitizeFilename(String originalFilename, String extension) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "image." + extension;
        }
        String trimmed = originalFilename.trim();
        return trimmed.length() > 255 ? trimmed.substring(0, 255) : trimmed;
    }
}
