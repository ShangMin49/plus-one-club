package com.plusoneclub.service;

import com.plusoneclub.dto.ActivityCreatedResponse;
import com.plusoneclub.dto.ActivityDetailResponse;
import com.plusoneclub.dto.ActivityImageResponse;
import com.plusoneclub.dto.ActivitySummaryResponse;
import com.plusoneclub.dto.CreateActivityRequest;
import com.plusoneclub.dto.RegistrationResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityImage;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.model.Registration;
import com.plusoneclub.model.TemplateImage;
import com.plusoneclub.repository.ActivityImageRepository;
import com.plusoneclub.repository.ActivityRepository;
import com.plusoneclub.repository.ActivityTemplateRepository;
import com.plusoneclub.repository.RegistrationRepository;
import com.plusoneclub.repository.TemplateImageRepository;
import com.plusoneclub.util.CodeGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 活動管理商業邏輯服務。
 */
@Service
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final RegistrationRepository registrationRepository;
    private final ActivityImageRepository activityImageRepository;
    private final ActivityTemplateRepository templateRepository;
    private final TemplateImageRepository templateImageRepository;
    private final ImageStorageService imageStorageService;
    private final CodeGenerator codeGenerator;
    private final Clock clock;

    public ActivityService(
            ActivityRepository activityRepository,
            RegistrationRepository registrationRepository,
            ActivityImageRepository activityImageRepository,
            ActivityTemplateRepository templateRepository,
            TemplateImageRepository templateImageRepository,
            ImageStorageService imageStorageService,
            CodeGenerator codeGenerator,
            Clock clock) {
        this.activityRepository = activityRepository;
        this.registrationRepository = registrationRepository;
        this.activityImageRepository = activityImageRepository;
        this.templateRepository = templateRepository;
        this.templateImageRepository = templateImageRepository;
        this.imageStorageService = imageStorageService;
        this.codeGenerator = codeGenerator;
        this.clock = clock;
    }

    /**
     * 取得活動列表，依建立時間降冪排序，並支援依狀態與分類篩選。
     */
    @Transactional(readOnly = true)
    public List<ActivitySummaryResponse> listActivities(ActivityStatus status, ActivityCategory category) {
        List<Activity> activities;
        if (status != null && category != null) {
            activities = activityRepository.findByStatusAndCategoryOrderByCreatedAtDesc(status, category);
        } else if (status != null) {
            activities = activityRepository.findByStatusOrderByCreatedAtDesc(status);
        } else if (category != null) {
            activities = activityRepository.findByCategoryOrderByCreatedAtDesc(category);
        } else {
            activities = activityRepository.findAllByOrderByCreatedAtDesc();
        }

        if (activities.isEmpty()) {
            return List.of();
        }

        List<UUID> activityIds = activities.stream().map(Activity::getId).toList();
        Map<UUID, Integer> countMap = new HashMap<>();
        for (Object[] row : registrationRepository.sumQuantityByActivityIds(activityIds)) {
            UUID id = (UUID) row[0];
            int total = ((Number) row[1]).intValue();
            countMap.put(id, total);
        }

        Map<UUID, Integer> imageCountMap = new HashMap<>();
        for (Object[] row : activityImageRepository.countByActivityIds(activityIds)) {
            UUID id = (UUID) row[0];
            int total = ((Number) row[1]).intValue();
            imageCountMap.put(id, total);
        }

        return activities.stream()
                .map(activity -> ActivitySummaryResponse.from(
                        activity,
                        countMap.getOrDefault(activity.getId(), 0),
                        imageCountMap.getOrDefault(activity.getId(), 0)))
                .toList();
    }

    /**
     * 建立新活動並產生一次性 6 碼團主管理碼。
     * 若帶入 templateId，會檢核範本存在與防重複開團（除非 forceCreate 為 true），
     * 並將範本菜單圖片獨立複製為活動圖片。
     */
    @Transactional
    public ActivityCreatedResponse createActivity(CreateActivityRequest request) {
        Instant now = Instant.now(clock);
        UUID templateId = request.templateId();

        if (templateId != null) {
            if (!templateRepository.existsById(templateId)) {
                throw ApiException.templateNotFound();
            }
            boolean force = Boolean.TRUE.equals(request.forceCreate());
            if (!force && !activityRepository.findActiveByTemplateId(templateId, now).isEmpty()) {
                throw ApiException.duplicateOpenActivity();
            }
        }

        Activity activity = new Activity();
        activity.setTitle(request.title().trim());
        activity.setCategory(request.category());
        activity.setDescription(request.description());
        activity.setHostName(request.hostName().trim());
        activity.setHostCode(codeGenerator.generate());
        activity.setMaxCapacity(request.maxCapacity());
        activity.setDeadline(request.deadline());
        activity.setStatus(ActivityStatus.OPEN);
        activity.setTemplateId(templateId);
        activity.setCreatedAt(now);
        activity.setUpdatedAt(now);

        Activity saved = activityRepository.save(activity);

        int copiedImageCount = 0;
        if (templateId != null) {
            List<TemplateImage> templateImages = templateImageRepository
                    .findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId);
            for (TemplateImage source : templateImages) {
                String copiedFilename = imageStorageService.copy(source.getStorageFilename());
                ActivityImage copied = new ActivityImage();
                copied.setActivity(saved);
                copied.setOriginalFilename(source.getOriginalFilename());
                copied.setContentType(source.getContentType());
                copied.setFileSize(source.getFileSize());
                copied.setStorageFilename(copiedFilename);
                copied.setDisplayOrder(source.getDisplayOrder());
                copied.setCreatedAt(now);
                activityImageRepository.save(copied);
                copiedImageCount++;
            }
        }

        return ActivityCreatedResponse.from(saved, copiedImageCount);
    }

    /**
     * 取得單一活動詳情、統計數量、菜單圖片與報名名單（依報名時間升冪排序）。
     */
    @Transactional(readOnly = true)
    public ActivityDetailResponse getActivityDetail(UUID activityId) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        List<Registration> registrations = registrationRepository.findByActivityIdOrderByCreatedAtAsc(activityId);
        int currentCount = registrations.stream()
                .mapToInt(Registration::getQuantity)
                .sum();
        int confirmedCount = registrations.stream()
                .filter(Registration::isConfirmed)
                .mapToInt(Registration::getQuantity)
                .sum();
        List<RegistrationResponse> registrationResponses = registrations.stream()
                .map(RegistrationResponse::from)
                .toList();

        List<ActivityImageResponse> imageResponses = activityImageRepository
                .findByActivityIdOrderByDisplayOrderAscCreatedAtAsc(activityId)
                .stream()
                .map(ActivityImageResponse::from)
                .toList();

        return ActivityDetailResponse.from(
                activity, currentCount, confirmedCount, registrationResponses, imageResponses);
    }

    /**
     * 團主關閉活動（冪等操作）。
     */
    @Transactional
    public ActivitySummaryResponse closeActivity(UUID activityId, String hostCode) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        if (hostCode == null || !activity.getHostCode().equals(hostCode)) {
            throw ApiException.invalidAuthCode();
        }

        if (activity.getStatus() != ActivityStatus.CLOSED) {
            activity.setStatus(ActivityStatus.CLOSED);
            activity.setUpdatedAt(Instant.now(clock));
            activity = activityRepository.save(activity);
        }

        int currentCount = registrationRepository.sumQuantityByActivityId(activityId);
        int imageCount = activityImageRepository.countByActivityId(activityId);
        return ActivitySummaryResponse.from(activity, currentCount, imageCount);
    }
}
