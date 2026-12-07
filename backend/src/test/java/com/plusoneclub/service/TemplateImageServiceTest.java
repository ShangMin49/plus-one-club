package com.plusoneclub.service;

import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.dto.TemplateImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityTemplate;
import com.plusoneclub.model.TemplateImage;
import com.plusoneclub.repository.ActivityTemplateRepository;
import com.plusoneclub.repository.TemplateImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TemplateImageService 的 Mockito 單元測試。
 */
@ExtendWith(MockitoExtension.class)
class TemplateImageServiceTest {

    @Mock
    private ActivityTemplateRepository templateRepository;

    @Mock
    private TemplateImageRepository templateImageRepository;

    @Mock
    private ImageStorageService imageStorageService;

    @Mock
    private TemplateService templateService;

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T14:00:00Z");

    private TemplateImageService templateImageService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        templateImageService = new TemplateImageService(
                templateRepository, templateImageRepository, imageStorageService, templateService, fixedClock);
    }

    @Test
    void uploadImages_validFiles_storesAndSavesInOrder() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        MockMultipartFile file1 = new MockMultipartFile("files", "menu1.jpg", "image/jpeg", "jpeg-bytes".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files", "   ", "IMAGE/PNG", "png-bytes".getBytes());

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(template, "ADMIN123", null);
        when(templateImageRepository.countByTemplateId(templateId)).thenReturn(1);
        when(templateImageRepository.findMaxDisplayOrderByTemplateId(templateId)).thenReturn(0);
        when(imageStorageService.store(file1, "jpg")).thenReturn("stored-1.jpg");
        when(imageStorageService.store(file2, "png")).thenReturn("stored-2.png");
        when(templateImageRepository.save(any(TemplateImage.class))).thenAnswer(inv -> {
            TemplateImage entity = inv.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });

        List<TemplateImageResponse> responses = templateImageService.uploadImages(
                templateId, "ADMIN123", null, List.of(file1, file2));

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).originalFilename()).isEqualTo("menu1.jpg");
        assertThat(responses.get(0).displayOrder()).isEqualTo(1);
        assertThat(responses.get(0).url()).startsWith("/api/templates/" + templateId + "/images/");
        assertThat(responses.get(1).originalFilename()).isEqualTo("image.png");
        assertThat(responses.get(1).displayOrder()).isEqualTo(2);
    }

    @Test
    void uploadImages_longFilename_truncatesTo255Chars() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        String longName = "a".repeat(300) + ".webp";
        MockMultipartFile file = new MockMultipartFile("files", longName, "image/webp", "webp-bytes".getBytes());

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(template, "ADMIN123", null);
        when(templateImageRepository.countByTemplateId(templateId)).thenReturn(0);
        when(templateImageRepository.findMaxDisplayOrderByTemplateId(templateId)).thenReturn(-1);
        when(imageStorageService.store(file, "webp")).thenReturn("stored.webp");
        when(templateImageRepository.save(any(TemplateImage.class))).thenAnswer(inv -> {
            TemplateImage entity = inv.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });

        List<TemplateImageResponse> responses = templateImageService.uploadImages(
                templateId, "ADMIN123", null, List.of(file));

        assertThat(responses.get(0).originalFilename()).hasSize(255);
    }

    @Test
    void uploadImages_templateNotFound_throws404() {
        UUID templateId = UUID.randomUUID();
        when(templateRepository.findById(templateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> templateImageService.uploadImages(templateId, "ADMIN123", null, List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.TEMPLATE_NOT_FOUND));
    }

    @Test
    void uploadImages_permissionDenied_throws403() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doThrow(ApiException.invalidAdminCode())
                .when(templateService).verifyModifyPermission(template, "BAD", null);

        assertThatThrownBy(() -> templateImageService.uploadImages(templateId, "BAD", null, List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ADMIN_CODE));
    }

    @Test
    void uploadImages_emptyFilesList_throws400InvalidImageFile() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(template, "ADMIN123", null);

        assertThatThrownBy(() -> templateImageService.uploadImages(templateId, "ADMIN123", null, List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));

        assertThatThrownBy(() -> templateImageService.uploadImages(templateId, "ADMIN123", null, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));
    }

    @Test
    void uploadImages_exceedsMaxCount_throws400ImageLimitExceeded() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        MockMultipartFile file1 = new MockMultipartFile("files", "a.jpg", "image/jpeg", "a".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files", "b.jpg", "image/jpeg", "b".getBytes());

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(template, "ADMIN123", null);
        when(templateImageRepository.countByTemplateId(templateId)).thenReturn(4);

        assertThatThrownBy(() -> templateImageService.uploadImages(
                templateId, "ADMIN123", null, List.of(file1, file2)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_LIMIT_EXCEEDED));
    }

    @Test
    void uploadImages_emptyFileOrUnsupportedMimeOrTooLarge_throwsExpectedErrors() {
        UUID templateId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(template, "ADMIN123", null);
        when(templateImageRepository.countByTemplateId(templateId)).thenReturn(0);

        // 空檔案
        MockMultipartFile emptyFile = new MockMultipartFile("files", "empty.jpg", "image/jpeg", new byte[0]);
        assertThatThrownBy(() -> templateImageService.uploadImages(
                templateId, "ADMIN123", null, List.of(emptyFile)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));

        // 不支援 MIME
        MockMultipartFile pdfFile = new MockMultipartFile("files", "doc.pdf", "application/pdf", "pdf".getBytes());
        assertThatThrownBy(() -> templateImageService.uploadImages(
                templateId, "ADMIN123", null, List.of(pdfFile)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));

        // 超過 5MB
        MultipartFile oversizedFile = new MockMultipartFile(
                "files", "huge.jpg", "image/jpeg", new byte[(int) ActivityImageService.MAX_FILE_SIZE_BYTES + 1]);
        assertThatThrownBy(() -> templateImageService.uploadImages(
                templateId, "ADMIN123", null, List.of(oversizedFile)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.FILE_TOO_LARGE));
    }

    @Test
    void getImageContent_found_returnsResourceAndMetadata() {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        TemplateImage image = new TemplateImage();
        image.setId(imageId);
        image.setTemplate(sampleTemplate(templateId));
        image.setContentType("image/gif");
        image.setFileSize(128L);
        image.setStorageFilename("safe.gif");

        ByteArrayResource resource = new ByteArrayResource("gif".getBytes());
        when(templateImageRepository.findByIdAndTemplateId(imageId, templateId)).thenReturn(Optional.of(image));
        when(imageStorageService.loadAsResource("safe.gif")).thenReturn(resource);

        ActivityImageService.ImageContent content = templateImageService.getImageContent(templateId, imageId);

        assertThat(content.resource()).isSameAs(resource);
        assertThat(content.contentType()).isEqualTo("image/gif");
        assertThat(content.fileSize()).isEqualTo(128L);
    }

    @Test
    void getImageContent_notFound_throws404() {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        when(templateImageRepository.findByIdAndTemplateId(imageId, templateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> templateImageService.getImageContent(templateId, imageId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));
    }

    @Test
    void deleteImage_valid_deletesRecordAndDiskFile() {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        TemplateImage image = new TemplateImage();
        image.setId(imageId);
        image.setTemplate(template);
        image.setStorageFilename("stored.jpg");

        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(template, null, "TPL001");
        when(templateImageRepository.findByIdAndTemplateId(imageId, templateId)).thenReturn(Optional.of(image));

        templateImageService.deleteImage(templateId, imageId, null, "TPL001");

        verify(templateImageRepository).delete(image);
        verify(imageStorageService).delete("stored.jpg");
    }

    @Test
    void deleteImage_imageNotFound_throws404() {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        ActivityTemplate template = sampleTemplate(templateId);
        when(templateRepository.findById(templateId)).thenReturn(Optional.of(template));
        doNothing().when(templateService).verifyModifyPermission(eq(template), eq("ADMIN123"), eq(null));
        when(templateImageRepository.findByIdAndTemplateId(imageId, templateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> templateImageService.deleteImage(templateId, imageId, "ADMIN123", null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));

        verify(imageStorageService, never()).delete(any());
    }

    private ActivityTemplate sampleTemplate(UUID id) {
        ActivityTemplate template = new ActivityTemplate();
        template.setId(id);
        template.setName("五十嵐飲料團");
        template.setTitle("週五下午茶");
        template.setCategory(ActivityCategory.DRINKS);
        template.setManageCode("TPL001");
        template.setCreatedAt(FIXED_NOW);
        template.setUpdatedAt(FIXED_NOW);
        return template;
    }
}
