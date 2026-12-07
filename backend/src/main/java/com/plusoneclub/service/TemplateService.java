package com.plusoneclub.service;

import com.plusoneclub.dto.ActivityTemplateCreatedResponse;
import com.plusoneclub.dto.ActivityTemplateResponse;
import com.plusoneclub.dto.CreateTemplateRequest;
import com.plusoneclub.dto.TemplateConfigResponse;
import com.plusoneclub.dto.TemplateImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityTemplate;
import com.plusoneclub.model.TemplateCreationMode;
import com.plusoneclub.model.TemplateImage;
import com.plusoneclub.repository.ActivityRepository;
import com.plusoneclub.repository.ActivityTemplateRepository;
import com.plusoneclub.repository.TemplateImageRepository;
import com.plusoneclub.util.CodeGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 團購範本管理與雙權限模式商業邏輯服務。
 */
@Service
public class TemplateService {

    private final ActivityTemplateRepository templateRepository;
    private final TemplateImageRepository templateImageRepository;
    private final ActivityRepository activityRepository;
    private final ImageStorageService imageStorageService;
    private final CodeGenerator codeGenerator;
    private final Clock clock;
    private final String adminCode;
    private final TemplateCreationMode creationMode;

    public TemplateService(
            ActivityTemplateRepository templateRepository,
            TemplateImageRepository templateImageRepository,
            ActivityRepository activityRepository,
            ImageStorageService imageStorageService,
            CodeGenerator codeGenerator,
            Clock clock,
            @Value("${app.admin-code:ADMIN123}") String adminCode,
            @Value("${app.template.creation-mode:ADMIN_ONLY}") TemplateCreationMode creationMode) {
        this.templateRepository = templateRepository;
        this.templateImageRepository = templateImageRepository;
        this.activityRepository = activityRepository;
        this.imageStorageService = imageStorageService;
        this.codeGenerator = codeGenerator;
        this.clock = clock;
        this.adminCode = adminCode;
        this.creationMode = creationMode;
    }

    /**
     * 取得目前範本建立權限模式設定。
     */
    public TemplateConfigResponse getConfig() {
        return new TemplateConfigResponse(creationMode);
    }

    /**
     * 取得團購範本列表（依建立時間降冪，含菜單圖片與即時 activeActivityId）。
     */
    @Transactional(readOnly = true)
    public List<ActivityTemplateResponse> listTemplates(ActivityCategory category) {
        List<ActivityTemplate> templates = category == null
                ? templateRepository.findAllByOrderByCreatedAtDesc()
                : templateRepository.findByCategoryOrderByCreatedAtDesc(category);

        if (templates.isEmpty()) {
            return List.of();
        }

        List<UUID> templateIds = templates.stream().map(ActivityTemplate::getId).toList();
        Map<UUID, List<TemplateImageResponse>> imagesByTemplate = new HashMap<>();
        for (TemplateImage image : templateImageRepository
                .findByTemplateIdInOrderByDisplayOrderAscCreatedAtAsc(templateIds)) {
            UUID tplId = image.getTemplate().getId();
            imagesByTemplate.computeIfAbsent(tplId, k -> new ArrayList<>())
                    .add(TemplateImageResponse.from(image));
        }

        Instant now = Instant.now(clock);
        Map<UUID, UUID> activeActivityByTemplate = new HashMap<>();
        for (Activity activity : activityRepository.findActiveByTemplateIds(templateIds, now)) {
            activeActivityByTemplate.putIfAbsent(activity.getTemplateId(), activity.getId());
        }

        return templates.stream()
                .map(tpl -> ActivityTemplateResponse.from(
                        tpl,
                        activeActivityByTemplate.get(tpl.getId()),
                        imagesByTemplate.getOrDefault(tpl.getId(), List.of())))
                .toList();
    }

    /**
     * 取得單一團購範本詳情。
     */
    @Transactional(readOnly = true)
    public ActivityTemplateResponse getTemplate(UUID templateId) {
        ActivityTemplate template = templateRepository.findById(templateId)
                .orElseThrow(ApiException::templateNotFound);
        return buildTemplateResponse(template);
    }

    /**
     * 建立團購範本。
     * ADMIN_ONLY 須驗證 X-Admin-Code；OPEN 免驗證並回傳一次性 manageCode。
     */
    @Transactional
    public ActivityTemplateCreatedResponse createTemplate(
            CreateTemplateRequest request,
            String adminCodeHeader) {
        if (creationMode == TemplateCreationMode.ADMIN_ONLY) {
            if (adminCodeHeader == null || !adminCode.equals(adminCodeHeader)) {
                throw ApiException.invalidAdminCode();
            }
        }

        Instant now = Instant.now(clock);
        ActivityTemplate template = new ActivityTemplate();
        template.setName(request.name().trim());
        template.setTitle(request.title().trim());
        template.setCategory(request.category());
        template.setDescription(request.description());
        template.setDefaultMaxCapacity(request.defaultMaxCapacity());
        template.setManageCode(codeGenerator.generate());
        template.setCreatedAt(now);
        template.setUpdatedAt(now);

        ActivityTemplate saved = templateRepository.save(template);
        String exposedCode = creationMode == TemplateCreationMode.OPEN ? saved.getManageCode() : null;
        return ActivityTemplateCreatedResponse.from(saved, exposedCode);
    }

    /**
     * 更新團購範本。
     */
    @Transactional
    public ActivityTemplateResponse updateTemplate(
            UUID templateId,
            CreateTemplateRequest request,
            String adminCodeHeader,
            String templateCodeHeader) {
        ActivityTemplate template = templateRepository.findById(templateId)
                .orElseThrow(ApiException::templateNotFound);

        verifyModifyPermission(template, adminCodeHeader, templateCodeHeader);

        template.setName(request.name().trim());
        template.setTitle(request.title().trim());
        template.setCategory(request.category());
        template.setDescription(request.description());
        template.setDefaultMaxCapacity(request.defaultMaxCapacity());
        template.setUpdatedAt(Instant.now(clock));

        ActivityTemplate saved = templateRepository.save(template);
        return buildTemplateResponse(saved);
    }

    /**
     * 刪除團購範本，同時清除磁碟範本圖並將既有活動的 templateId 設為 null。
     */
    @Transactional
    public void deleteTemplate(
            UUID templateId,
            String adminCodeHeader,
            String templateCodeHeader) {
        ActivityTemplate template = templateRepository.findById(templateId)
                .orElseThrow(ApiException::templateNotFound);

        verifyModifyPermission(template, adminCodeHeader, templateCodeHeader);

        List<String> storageFilenames = templateImageRepository
                .findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId)
                .stream()
                .map(TemplateImage::getStorageFilename)
                .toList();

        activityRepository.clearTemplateId(templateId);
        templateImageRepository.deleteByTemplateId(templateId);
        templateRepository.delete(template);

        for (String filename : storageFilenames) {
            imageStorageService.delete(filename);
        }
    }

    /**
     * 驗證修改或刪除範本（含範本圖片管理）的權限。
     */
    public void verifyModifyPermission(
            ActivityTemplate template,
            String adminCodeHeader,
            String templateCodeHeader) {
        if (creationMode == TemplateCreationMode.ADMIN_ONLY) {
            if (adminCodeHeader == null || !adminCode.equals(adminCodeHeader)) {
                throw ApiException.invalidAdminCode();
            }
            return;
        }

        boolean isAdmin = adminCodeHeader != null && adminCode.equals(adminCodeHeader);
        boolean isOwner = templateCodeHeader != null && template.getManageCode().equals(templateCodeHeader);
        if (!isAdmin && !isOwner) {
            throw ApiException.invalidAuthCode();
        }
    }

    private ActivityTemplateResponse buildTemplateResponse(ActivityTemplate template) {
        UUID templateId = template.getId();
        List<TemplateImageResponse> images = templateImageRepository
                .findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId)
                .stream()
                .map(TemplateImageResponse::from)
                .toList();
        UUID activeActivityId = activityRepository.findActiveByTemplateId(templateId, Instant.now(clock))
                .stream()
                .findFirst()
                .map(Activity::getId)
                .orElse(null);
        return ActivityTemplateResponse.from(template, activeActivityId, images);
    }
}
