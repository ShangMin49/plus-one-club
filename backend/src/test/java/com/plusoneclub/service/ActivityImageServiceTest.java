package com.plusoneclub.service;

import com.plusoneclub.dto.ActivityImageResponse;
import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityImage;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.repository.ActivityImageRepository;
import com.plusoneclub.repository.ActivityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ActivityImageService 的 Mockito 單元測試。
 */
@ExtendWith(MockitoExtension.class)
class ActivityImageServiceTest {

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private ActivityImageRepository activityImageRepository;

    @Mock
    private ImageStorageService imageStorageService;

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T14:00:00Z");

    private ActivityImageService activityImageService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        activityImageService = new ActivityImageService(
                activityRepository, activityImageRepository, imageStorageService, fixedClock);
    }

    @Test
    void uploadImages_validMultipleFiles_storesAndReturnsResponses() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId);
        MockMultipartFile f1 = new MockMultipartFile("files", "menu1.jpg", "image/jpeg", "img1".getBytes());
        MockMultipartFile f2 = new MockMultipartFile("files", "   ", "image/png", "img2".getBytes());
        String longName = "a".repeat(300) + ".webp";
        MockMultipartFile f3 = new MockMultipartFile("files", longName, "image/webp", "img3".getBytes());

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(activityImageRepository.countByActivityId(activityId)).thenReturn(1);
        when(activityImageRepository.findMaxDisplayOrderByActivityId(activityId)).thenReturn(2);
        when(imageStorageService.store(eq(f1), eq("jpg"))).thenReturn("uuid1.jpg");
        when(imageStorageService.store(eq(f2), eq("png"))).thenReturn("uuid2.png");
        when(imageStorageService.store(eq(f3), eq("webp"))).thenReturn("uuid3.webp");
        when(activityImageRepository.save(any(ActivityImage.class))).thenAnswer(inv -> {
            ActivityImage entity = inv.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });

        List<ActivityImageResponse> results = activityImageService.uploadImages(
                activityId, "HOST01", List.of(f1, f2, f3));

        assertThat(results).hasSize(3);
        assertThat(results.get(0).originalFilename()).isEqualTo("menu1.jpg");
        assertThat(results.get(0).displayOrder()).isEqualTo(3);
        assertThat(results.get(1).originalFilename()).isEqualTo("image.png");
        assertThat(results.get(1).displayOrder()).isEqualTo(4);
        assertThat(results.get(2).originalFilename()).hasSize(255);
        assertThat(results.get(2).displayOrder()).isEqualTo(5);
    }

    @Test
    void uploadImages_activityNotFound_throws404() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND));
    }

    @Test
    void uploadImages_invalidHostCode_throws403() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity(activityId)));

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, null, List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "BAD000", List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));
    }

    @Test
    void uploadImages_emptyFilesList_throws400InvalidImageFile() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity(activityId)));

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));
    }

    @Test
    void uploadImages_exceedsMaxCount_throws400ImageLimitExceeded() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity(activityId)));
        when(activityImageRepository.countByActivityId(activityId)).thenReturn(4);

        MockMultipartFile f1 = new MockMultipartFile("files", "a.jpg", "image/jpeg", "1".getBytes());
        MockMultipartFile f2 = new MockMultipartFile("files", "b.jpg", "image/jpeg", "2".getBytes());

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of(f1, f2)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_LIMIT_EXCEEDED));
    }

    @Test
    void uploadImages_emptyOrNullFile_throws400InvalidImageFile() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity(activityId)));
        when(activityImageRepository.countByActivityId(activityId)).thenReturn(0);

        MockMultipartFile empty = new MockMultipartFile("files", "empty.jpg", "image/jpeg", new byte[0]);
        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of(empty)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));

        assertThatThrownBy(() -> activityImageService.uploadImages(
                activityId, "HOST01", Collections.singletonList(null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));
    }

    @Test
    void uploadImages_fileTooLarge_throws413FileTooLarge() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity(activityId)));
        when(activityImageRepository.countByActivityId(activityId)).thenReturn(0);

        MultipartFile oversized = mock(MultipartFile.class);
        when(oversized.isEmpty()).thenReturn(false);
        when(oversized.getSize()).thenReturn(ActivityImageService.MAX_FILE_SIZE_BYTES + 1);

        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of(oversized)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
                    assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FILE_TOO_LARGE);
                });
    }

    @Test
    void uploadImages_unsupportedMimeType_throws400InvalidImageFile() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(sampleActivity(activityId)));
        when(activityImageRepository.countByActivityId(activityId)).thenReturn(0);

        MockMultipartFile pdf = new MockMultipartFile("files", "menu.pdf", "application/pdf", "pdf".getBytes());
        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of(pdf)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));

        MockMultipartFile nullType = new MockMultipartFile("files", "menu.bin", null, "bin".getBytes());
        assertThatThrownBy(() -> activityImageService.uploadImages(activityId, "HOST01", List.of(nullType)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_IMAGE_FILE));
    }

    @Test
    void getImageContent_found_returnsResourceAndMetadata() {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        ActivityImage image = sampleImage(imageId, sampleActivity(activityId));
        Resource resource = new ByteArrayResource("data".getBytes());

        when(activityImageRepository.findByIdAndActivityId(imageId, activityId)).thenReturn(Optional.of(image));
        when(imageStorageService.loadAsResource("safe-uuid.jpg")).thenReturn(resource);

        ActivityImageService.ImageContent content = activityImageService.getImageContent(activityId, imageId);

        assertThat(content.resource()).isSameAs(resource);
        assertThat(content.contentType()).isEqualTo("image/jpeg");
        assertThat(content.fileSize()).isEqualTo(123L);
    }

    @Test
    void getImageContent_notFound_throws404() {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        when(activityImageRepository.findByIdAndActivityId(imageId, activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityImageService.getImageContent(activityId, imageId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));
    }

    @Test
    void deleteImage_validHost_deletesDbRecordAndDiskFile() {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId);
        ActivityImage image = sampleImage(imageId, activity);

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(activityImageRepository.findByIdAndActivityId(imageId, activityId)).thenReturn(Optional.of(image));

        activityImageService.deleteImage(activityId, imageId, "HOST01");

        verify(activityImageRepository).delete(image);
        verify(imageStorageService).delete("safe-uuid.jpg");
    }

    @Test
    void deleteImage_activityNotFoundOrInvalidHostOrImageNotFound_throwsExpectedErrors() {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();

        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> activityImageService.deleteImage(activityId, imageId, "HOST01"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND));

        Activity activity = sampleActivity(activityId);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        assertThatThrownBy(() -> activityImageService.deleteImage(activityId, imageId, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));

        assertThatThrownBy(() -> activityImageService.deleteImage(activityId, imageId, "WRONG1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));

        when(activityImageRepository.findByIdAndActivityId(imageId, activityId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> activityImageService.deleteImage(activityId, imageId, "HOST01"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));
    }

    private Activity sampleActivity(UUID id) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setTitle("測試活動");
        activity.setCategory(ActivityCategory.DRINKS);
        activity.setHostName("小明");
        activity.setHostCode("HOST01");
        activity.setStatus(ActivityStatus.OPEN);
        activity.setCreatedAt(FIXED_NOW);
        activity.setUpdatedAt(FIXED_NOW);
        return activity;
    }

    private ActivityImage sampleImage(UUID id, Activity activity) {
        ActivityImage image = new ActivityImage();
        image.setId(id);
        image.setActivity(activity);
        image.setOriginalFilename("menu.jpg");
        image.setContentType("image/jpeg");
        image.setFileSize(123L);
        image.setStorageFilename("safe-uuid.jpg");
        image.setDisplayOrder(0);
        image.setCreatedAt(FIXED_NOW);
        return image;
    }
}
