package com.plusoneclub.service;

import com.plusoneclub.dto.ActivityTemplateCreatedResponse;
import com.plusoneclub.dto.ActivityTemplateResponse;
import com.plusoneclub.dto.CreateTemplateRequest;
import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.dto.TemplateConfigResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.model.ActivityTemplate;
import com.plusoneclub.model.TemplateCreationMode;
import com.plusoneclub.model.TemplateImage;
import com.plusoneclub.repository.ActivityRepository;
import com.plusoneclub.repository.ActivityTemplateRepository;
import com.plusoneclub.repository.TemplateImageRepository;
import com.plusoneclub.util.CodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TemplateService 的 Mockito 單元測試。
 */
@ExtendWith(MockitoExtension.class)
class TemplateServiceTest {

    @Mock
    private ActivityTemplateRepository templateRepository;

    @Mock
    private TemplateImageRepository templateImageRepository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private ImageStorageService imageStorageService;

    @Mock
    private CodeGenerator codeGenerator;

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T14:00:00Z");
    private static final String ADMIN_CODE = "ADMIN123";

    private Clock fixedClock;
    private TemplateService adminOnlyService;
    private TemplateService openModeService;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        adminOnlyService = new TemplateService(
                templateRepository, templateImageRepository, activityRepository,
                imageStorageService, codeGenerator, fixedClock, ADMIN_CODE, TemplateCreationMode.ADMIN_ONLY);
        openModeService = new TemplateService(
                templateRepository, templateImageRepository, activityRepository,
                imageStorageService, codeGenerator, fixedClock, ADMIN_CODE, TemplateCreationMode.OPEN);
    }

    @Test
    void getConfig_returnsConfiguredMode() {
        TemplateConfigResponse adminConfig = adminOnlyService.getConfig();
        TemplateConfigResponse openConfig = openModeService.getConfig();

        assertThat(adminConfig.creationMode()).isEqualTo(TemplateCreationMode.ADMIN_ONLY);
        assertThat(openConfig.creationMode()).isEqualTo(TemplateCreationMode.OPEN);
    }

    @Test
    void listTemplates_aggregatesImagesAndActiveActivityId() {
        UUID t1Id = UUID.randomUUID();
        UUID t2Id = UUID.randomUUID();
        ActivityTemplate t1 = sampleTemplate(t1Id, "五十嵐飲料團", ActivityCategory.DRINKS);
        ActivityTemplate t2 = sampleTemplate(t2Id, "大安羽球團", ActivityCategory.BADMINTON);

        TemplateImage img = sampleImage(UUID.randomUUID(), t1, "menu1.jpg", 0);

        UUID activeId1 = UUID.randomUUID();
        UUID activeId2 = UUID.randomUUID();
        Activity a1 = sampleActiveActivity(activeId1, t1Id);
        Activity a2 = sampleActiveActivity(activeId2, t1Id);

        when(templateRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(t1, t2));
        when(templateImageRepository.findByTemplateIdInOrderByDisplayOrderAscCreatedAtAsc(List.of(t1Id, t2Id)))
                .thenReturn(List.of(img));
        when(activityRepository.findActiveByTemplateIds(List.of(t1Id, t2Id), FIXED_NOW))
                .thenReturn(List.of(a1, a2));

        List<ActivityTemplateResponse> result = adminOnlyService.listTemplates(null);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).id()).isEqualTo(t1Id);
        assertThat(result.get(0).activeActivityId()).isEqualTo(activeId1);
        assertThat(result.get(0).images()).hasSize(1);
        assertThat(result.get(1).id()).isEqualTo(t2Id);
        assertThat(result.get(1).activeActivityId()).isNull();
        assertThat(result.get(1).images()).isEmpty();
    }

    @Test
    void listTemplates_byCategoryEmpty_skipsBatchQueries() {
        when(templateRepository.findByCategoryOrderByCreatedAtDesc(ActivityCategory.GROUP_BUY))
                .thenReturn(List.of());

        List<ActivityTemplateResponse> result = adminOnlyService.listTemplates(ActivityCategory.GROUP_BUY);

        assertThat(result).isEmpty();
        verify(templateImageRepository, never()).findByTemplateIdInOrderByDisplayOrderAscCreatedAtAsc(any());
        verify(activityRepository, never()).findActiveByTemplateIds(any(), any());
    }

    @Test
    void getTemplate_found_returnsResponseWithImagesAndActiveActivity() {
        UUID templateId = UUID.randomUUID();
        UUID activeId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId, "五十嵐飲料團", ActivityCategory.DRINKS);
        TemplateImage img = sampleImage(UUID.randomUUID(), template, "menu.jpg", 0);
        Activity active = sampleActiveActivity(activeId, templateId);

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        when(templateImageRepository.findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId))
                .thenReturn(List.of(img));
        when(activityRepository.findActiveByTemplateId(templateId, FIXED_NOW)).thenReturn(List.of(active));

        ActivityTemplateResponse response = adminOnlyService.getTemplate(templateId);

        assertThat(response.id()).isEqualTo(templateId);
        assertThat(response.activeActivityId()).isEqualTo(activeId);
        assertThat(response.images()).hasSize(1);
    }

    @Test
    void getTemplate_notFound_throws404() {
        UUID templateId = UUID.randomUUID();
        when(templateRepository.findById(templateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminOnlyService.getTemplate(templateId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_NOT_FOUND);
                });
    }

    @Test
    void createTemplate_adminOnly_validAdminCode_hidesManageCode() {
        UUID generatedId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                " 五十嵐飲料團 ", " 週五下午茶 ", ActivityCategory.DRINKS, "備註", 20);
        when(codeGenerator.generate()).thenReturn("T9P4K2");
        when(templateRepository.save(any(ActivityTemplate.class))).thenAnswer(inv -> {
            ActivityTemplate entity = inv.getArgument(0);
            entity.setId(generatedId);
            return entity;
        });

        ActivityTemplateCreatedResponse response = adminOnlyService.createTemplate(request, ADMIN_CODE);

        assertThat(response.id()).isEqualTo(generatedId);
        assertThat(response.name()).isEqualTo("五十嵐飲料團");
        assertThat(response.title()).isEqualTo("週五下午茶");
        assertThat(response.manageCode()).isNull();
        assertThat(response.images()).isEmpty();
    }

    @Test
    void createTemplate_adminOnly_missingOrWrongCode_throws403InvalidAdminCode() {
        CreateTemplateRequest request = new CreateTemplateRequest(
                "五十嵐飲料團", "週五下午茶", ActivityCategory.DRINKS, null, null);

        assertThatThrownBy(() -> adminOnlyService.createTemplate(request, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ADMIN_CODE));

        assertThatThrownBy(() -> adminOnlyService.createTemplate(request, "WRONG"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ADMIN_CODE));
    }

    @Test
    void createTemplate_openMode_withoutAdminCode_exposesManageCode() {
        UUID generatedId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                "迷客夏飲料團", "週三下午茶", ActivityCategory.DRINKS, null, 15);
        when(codeGenerator.generate()).thenReturn("OPEN88");
        when(templateRepository.save(any(ActivityTemplate.class))).thenAnswer(inv -> {
            ActivityTemplate entity = inv.getArgument(0);
            entity.setId(generatedId);
            return entity;
        });

        ActivityTemplateCreatedResponse response = openModeService.createTemplate(request, null);

        assertThat(response.id()).isEqualTo(generatedId);
        assertThat(response.manageCode()).isEqualTo("OPEN88");
    }

    @Test
    void updateTemplate_adminOnly_succeedsWithAdminCode() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate existing = sampleTemplate(templateId, "舊名稱", ActivityCategory.DRINKS);
        CreateTemplateRequest request = new CreateTemplateRequest(
                " 新名稱 ", " 新標題 ", ActivityCategory.GROUP_BUY, "新說明", 30);

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(existing));
        when(templateRepository.save(any(ActivityTemplate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(templateImageRepository.findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId))
                .thenReturn(List.of());
        when(activityRepository.findActiveByTemplateId(templateId, FIXED_NOW)).thenReturn(List.of());

        ActivityTemplateResponse updated = adminOnlyService.updateTemplate(templateId, request, ADMIN_CODE, null);

        assertThat(updated.name()).isEqualTo("新名稱");
        assertThat(updated.title()).isEqualTo("新標題");
        assertThat(updated.category()).isEqualTo(ActivityCategory.GROUP_BUY);
        assertThat(updated.defaultMaxCapacity()).isEqualTo(30);
    }

    @Test
    void updateTemplate_openMode_allowsOwnerOrAdminAndRejectsInvalid() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate existing = sampleTemplate(templateId, "舊名稱", ActivityCategory.DRINKS);
        CreateTemplateRequest request = new CreateTemplateRequest(
                "新名稱", "新標題", ActivityCategory.DRINKS, null, null);

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(existing));
        when(templateRepository.save(any(ActivityTemplate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(templateImageRepository.findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId))
                .thenReturn(List.of());
        when(activityRepository.findActiveByTemplateId(templateId, FIXED_NOW)).thenReturn(List.of());

        // 憑 X-Template-Code 更新成功
        ActivityTemplateResponse byOwner = openModeService.updateTemplate(templateId, request, null, "TPL001");
        assertThat(byOwner.name()).isEqualTo("新名稱");

        // 憑 X-Admin-Code 更新成功
        ActivityTemplateResponse byAdmin = openModeService.updateTemplate(templateId, request, ADMIN_CODE, null);
        assertThat(byAdmin.name()).isEqualTo("新名稱");

        // 驗證碼皆錯誤時拒絕
        assertThatThrownBy(() -> openModeService.updateTemplate(templateId, request, "BAD", "WRONG"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));
    }

    @Test
    void updateTemplate_notFound_throws404() {
        UUID templateId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                "名稱", "標題", ActivityCategory.OTHER, null, null);
        when(templateRepository.findById(templateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminOnlyService.updateTemplate(templateId, request, ADMIN_CODE, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.TEMPLATE_NOT_FOUND));
    }

    @Test
    void deleteTemplate_clearsActivityTemplateIdAndDeletesImagesAndStorageFiles() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate existing = sampleTemplate(templateId, "五十嵐", ActivityCategory.DRINKS);
        TemplateImage img1 = sampleImage(UUID.randomUUID(), existing, "file1.jpg", 0);
        TemplateImage img2 = sampleImage(UUID.randomUUID(), existing, "file2.png", 1);

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(existing));
        when(templateImageRepository.findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(templateId))
                .thenReturn(List.of(img1, img2));

        adminOnlyService.deleteTemplate(templateId, ADMIN_CODE, null);

        verify(activityRepository).clearTemplateId(templateId);
        verify(templateImageRepository).deleteByTemplateId(templateId);
        verify(templateRepository).delete(existing);
        verify(imageStorageService).delete("file1.jpg");
        verify(imageStorageService).delete("file2.png");
    }

    @Test
    void deleteTemplate_notFound_throws404() {
        UUID templateId = UUID.randomUUID();
        when(templateRepository.findById(templateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminOnlyService.deleteTemplate(templateId, ADMIN_CODE, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.TEMPLATE_NOT_FOUND));
    }

    @Test
    void verifyModifyPermission_adminOnly_rejectsTemplateCodeOnly() {
        ActivityTemplate template = sampleTemplate(UUID.randomUUID(), "五十嵐", ActivityCategory.DRINKS);

        assertThatThrownBy(() -> adminOnlyService.verifyModifyPermission(template, null, "TPL001"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ADMIN_CODE));
    }

    private ActivityTemplate sampleTemplate(UUID id, String name, ActivityCategory category) {
        ActivityTemplate template = new ActivityTemplate();
        template.setId(id);
        template.setName(name);
        template.setTitle("預設標題");
        template.setCategory(category);
        template.setDescription("說明");
        template.setDefaultMaxCapacity(20);
        template.setManageCode("TPL001");
        template.setCreatedAt(FIXED_NOW.minusSeconds(3600));
        template.setUpdatedAt(FIXED_NOW.minusSeconds(3600));
        return template;
    }

    private TemplateImage sampleImage(UUID id, ActivityTemplate template, String storageFilename, int order) {
        TemplateImage img = new TemplateImage();
        img.setId(id);
        img.setTemplate(template);
        img.setOriginalFilename("menu.jpg");
        img.setContentType("image/jpeg");
        img.setFileSize(1024L);
        img.setStorageFilename(storageFilename);
        img.setDisplayOrder(order);
        img.setCreatedAt(FIXED_NOW);
        return img;
    }

    private Activity sampleActiveActivity(UUID id, UUID templateId) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setTemplateId(templateId);
        activity.setStatus(ActivityStatus.OPEN);
        activity.setCreatedAt(FIXED_NOW);
        return activity;
    }
}
