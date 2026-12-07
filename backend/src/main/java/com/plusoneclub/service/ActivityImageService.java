package com.plusoneclub.service;

import com.plusoneclub.dto.ActivityImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityImage;
import com.plusoneclub.repository.ActivityImageRepository;
import com.plusoneclub.repository.ActivityRepository;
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
 * 活動菜單圖片管理商業邏輯服務。
 */
@Service
public class ActivityImageService {

    public static final int MAX_IMAGES_PER_ACTIVITY = 5;
    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> ALLOWED_MIME_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif"
    );

    private final ActivityRepository activityRepository;
    private final ActivityImageRepository activityImageRepository;
    private final ImageStorageService imageStorageService;
    private final Clock clock;

    public ActivityImageService(
            ActivityRepository activityRepository,
            ActivityImageRepository activityImageRepository,
            ImageStorageService imageStorageService,
            Clock clock) {
        this.activityRepository = activityRepository;
        this.activityImageRepository = activityImageRepository;
        this.imageStorageService = imageStorageService;
        this.clock = clock;
    }

    /**
     * 圖片二進位讀取結果封裝。
     */
    public record ImageContent(Resource resource, String contentType, long fileSize) {
    }

    /**
     * 團主上傳 1 至多張活動菜單圖片（JPEG/PNG/WebP/GIF，單張 <= 5MB，單活動總張數 <= 5 張）。
     */
    @Transactional
    public List<ActivityImageResponse> uploadImages(
            UUID activityId,
            String hostCode,
            List<MultipartFile> files) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        if (hostCode == null || !activity.getHostCode().equals(hostCode)) {
            throw ApiException.invalidAuthCode();
        }

        if (files == null || files.isEmpty()) {
            throw ApiException.invalidImageFile("請至少選擇一張圖片檔案");
        }

        int existingCount = activityImageRepository.countByActivityId(activityId);
        if (existingCount + files.size() > MAX_IMAGES_PER_ACTIVITY) {
            throw ApiException.imageLimitExceeded();
        }

        List<String> normalizedTypes = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                throw ApiException.invalidImageFile("圖片檔案不可為空");
            }
            if (file.getSize() > MAX_FILE_SIZE_BYTES) {
                throw ApiException.fileTooLarge();
            }
            String contentType = file.getContentType();
            String normalizedType = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
            if (!ALLOWED_MIME_TYPES.containsKey(normalizedType)) {
                throw ApiException.invalidImageFile("僅支援 JPEG、PNG、WebP、GIF 圖片格式");
            }
            normalizedTypes.add(normalizedType);
        }

        int nextOrder = activityImageRepository.findMaxDisplayOrderByActivityId(activityId) + 1;
        Instant now = Instant.now(clock);
        List<ActivityImageResponse> responses = new ArrayList<>(files.size());

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            String normalizedType = normalizedTypes.get(i);
            String extension = ALLOWED_MIME_TYPES.get(normalizedType);
            String storageFilename = imageStorageService.store(file, extension);

            ActivityImage entity = new ActivityImage();
            entity.setActivity(activity);
            entity.setOriginalFilename(sanitizeOriginalFilename(file.getOriginalFilename(), extension));
            entity.setContentType(normalizedType);
            entity.setFileSize(file.getSize());
            entity.setStorageFilename(storageFilename);
            entity.setDisplayOrder(nextOrder + i);
            entity.setCreatedAt(now);

            ActivityImage saved = activityImageRepository.save(entity);
            responses.add(ActivityImageResponse.from(saved));
        }

        return responses;
    }

    /**
     * 取得指定活動圖片之二進位資源與 Content-Type。
     */
    @Transactional(readOnly = true)
    public ImageContent getImageContent(UUID activityId, UUID imageId) {
        ActivityImage image = activityImageRepository.findByIdAndActivityId(imageId, activityId)
                .orElseThrow(ApiException::imageNotFound);
        Resource resource = imageStorageService.loadAsResource(image.getStorageFilename());
        return new ImageContent(resource, image.getContentType(), image.getFileSize());
    }

    /**
     * 團主刪除指定活動圖片（同步移除資料庫紀錄與磁碟檔案）。
     */
    @Transactional
    public void deleteImage(UUID activityId, UUID imageId, String hostCode) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        if (hostCode == null || !activity.getHostCode().equals(hostCode)) {
            throw ApiException.invalidAuthCode();
        }

        ActivityImage image = activityImageRepository.findByIdAndActivityId(imageId, activityId)
                .orElseThrow(ApiException::imageNotFound);

        String storageFilename = image.getStorageFilename();
        activityImageRepository.delete(image);
        imageStorageService.delete(storageFilename);
    }

    private String sanitizeOriginalFilename(String originalFilename, String extension) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "image." + extension;
        }
        String trimmed = originalFilename.trim();
        return trimmed.length() > 255 ? trimmed.substring(0, 255) : trimmed;
    }
}
