package com.plusoneclub.service;

import com.plusoneclub.dto.ActivityCreatedResponse;
import com.plusoneclub.dto.ActivityDetailResponse;
import com.plusoneclub.dto.ActivitySummaryResponse;
import com.plusoneclub.dto.CreateActivityRequest;
import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityImage;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.model.Registration;
import com.plusoneclub.repository.ActivityImageRepository;
import com.plusoneclub.repository.ActivityRepository;
import com.plusoneclub.repository.RegistrationRepository;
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
 * ActivityService 的 Mockito 單元測試。
 */
@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private ActivityImageRepository activityImageRepository;

    @Mock
    private CodeGenerator codeGenerator;

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T14:00:00Z");

    private ActivityService activityService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        activityService = new ActivityService(
                activityRepository, registrationRepository, activityImageRepository, codeGenerator, fixedClock);
    }

    @Test
    void listActivities_noFilters_aggregatesCountsAndDefaultsMissingToZero() {
        Activity a1 = sampleActivity(UUID.randomUUID(), ActivityStatus.OPEN, ActivityCategory.DRINKS);
        Activity a2 = sampleActivity(UUID.randomUUID(), ActivityStatus.CLOSED, ActivityCategory.DINING);
        when(activityRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(a1, a2));
        when(registrationRepository.sumQuantityByActivityIds(List.of(a1.getId(), a2.getId())))
                .thenReturn(List.<Object[]>of(new Object[]{a1.getId(), 5L}));
        when(activityImageRepository.countByActivityIds(List.of(a1.getId(), a2.getId())))
                .thenReturn(List.<Object[]>of(new Object[]{a1.getId(), 2L}));

        List<ActivitySummaryResponse> result = activityService.listActivities(null, null);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).currentCount()).isEqualTo(5);
        assertThat(result.get(0).imageCount()).isEqualTo(2);
        assertThat(result.get(1).currentCount()).isEqualTo(0);
        assertThat(result.get(1).imageCount()).isEqualTo(0);
    }

    @Test
    void listActivities_emptyList_skipsAggregationQuery() {
        when(activityRepository.findByStatusOrderByCreatedAtDesc(ActivityStatus.OPEN)).thenReturn(List.of());

        List<ActivitySummaryResponse> result = activityService.listActivities(ActivityStatus.OPEN, null);

        assertThat(result).isEmpty();
        verify(registrationRepository, never()).sumQuantityByActivityIds(any());
    }

    @Test
    void listActivities_byCategoryOnly_usesCategoryQuery() {
        Activity a1 = sampleActivity(UUID.randomUUID(), ActivityStatus.OPEN, ActivityCategory.BADMINTON);
        when(activityRepository.findByCategoryOrderByCreatedAtDesc(ActivityCategory.BADMINTON))
                .thenReturn(List.of(a1));
        when(registrationRepository.sumQuantityByActivityIds(List.of(a1.getId()))).thenReturn(List.of());

        List<ActivitySummaryResponse> result = activityService.listActivities(null, ActivityCategory.BADMINTON);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).category()).isEqualTo(ActivityCategory.BADMINTON);
    }

    @Test
    void listActivities_byStatusAndCategory_usesCombinedQuery() {
        Activity a1 = sampleActivity(UUID.randomUUID(), ActivityStatus.OPEN, ActivityCategory.GROUP_BUY);
        when(activityRepository.findByStatusAndCategoryOrderByCreatedAtDesc(
                ActivityStatus.OPEN, ActivityCategory.GROUP_BUY))
                .thenReturn(List.of(a1));
        when(registrationRepository.sumQuantityByActivityIds(List.of(a1.getId()))).thenReturn(List.of());

        List<ActivitySummaryResponse> result = activityService.listActivities(
                ActivityStatus.OPEN, ActivityCategory.GROUP_BUY);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).status()).isEqualTo(ActivityStatus.OPEN);
    }

    @Test
    void createActivity_generatesHostCodeAndReturnsCreatedResponse() {
        CreateActivityRequest request = new CreateActivityRequest(
                " 週五下午茶 ", ActivityCategory.DRINKS, "14:30 結單", " 小明 ", 10, FIXED_NOW.plusSeconds(3600));
        UUID generatedId = UUID.randomUUID();
        when(codeGenerator.generate()).thenReturn("H3K8M1");
        when(activityRepository.save(any(Activity.class))).thenAnswer(invocation -> {
            Activity entity = invocation.getArgument(0);
            entity.setId(generatedId);
            return entity;
        });

        ActivityCreatedResponse response = activityService.createActivity(request);

        assertThat(response.id()).isEqualTo(generatedId);
        assertThat(response.title()).isEqualTo("週五下午茶");
        assertThat(response.hostName()).isEqualTo("小明");
        assertThat(response.hostCode()).isEqualTo("H3K8M1");
        assertThat(response.status()).isEqualTo(ActivityStatus.OPEN);
        assertThat(response.currentCount()).isEqualTo(0);
        assertThat(response.createdAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void getActivityDetail_calculatesCurrentAndConfirmedCounts() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, ActivityCategory.DRINKS);

        Registration r1 = new Registration();
        r1.setId(UUID.randomUUID());
        r1.setActivity(activity);
        r1.setParticipantName("小華");
        r1.setQuantity(2);
        r1.setConfirmed(true);
        r1.setCancelCode("AAA111");
        r1.setCreatedAt(FIXED_NOW);

        Registration r2 = new Registration();
        r2.setId(UUID.randomUUID());
        r2.setActivity(activity);
        r2.setParticipantName("小美");
        r2.setQuantity(3);
        r2.setConfirmed(false);
        r2.setCancelCode("BBB222");
        r2.setCreatedAt(FIXED_NOW.plusSeconds(60));

        ActivityImage img = new ActivityImage();
        img.setId(UUID.randomUUID());
        img.setActivity(activity);
        img.setOriginalFilename("menu.jpg");
        img.setContentType("image/jpeg");
        img.setFileSize(512L);
        img.setStorageFilename("safe.jpg");
        img.setDisplayOrder(0);
        img.setCreatedAt(FIXED_NOW);

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByActivityIdOrderByCreatedAtAsc(activityId)).thenReturn(List.of(r1, r2));
        when(activityImageRepository.findByActivityIdOrderByDisplayOrderAscCreatedAtAsc(activityId))
                .thenReturn(List.of(img));

        ActivityDetailResponse detail = activityService.getActivityDetail(activityId);

        assertThat(detail.currentCount()).isEqualTo(5);
        assertThat(detail.confirmedCount()).isEqualTo(2);
        assertThat(detail.imageCount()).isEqualTo(1);
        assertThat(detail.images()).hasSize(1);
        assertThat(detail.registrations()).hasSize(2);
        assertThat(detail.registrations().get(0).participantName()).isEqualTo("小華");
    }

    @Test
    void getActivityDetail_notFound_throws404() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityService.getActivityDetail(activityId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND);
                });
    }

    @Test
    void closeActivity_openActivity_updatesStatusAndSaves() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, ActivityCategory.DRINKS);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(registrationRepository.sumQuantityByActivityId(activityId)).thenReturn(4);

        ActivitySummaryResponse response = activityService.closeActivity(activityId, "HOST01");

        assertThat(response.status()).isEqualTo(ActivityStatus.CLOSED);
        assertThat(response.currentCount()).isEqualTo(4);
        verify(activityRepository).save(activity);
    }

    @Test
    void closeActivity_alreadyClosed_isIdempotent() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.CLOSED, ActivityCategory.DRINKS);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.sumQuantityByActivityId(activityId)).thenReturn(2);

        ActivitySummaryResponse response = activityService.closeActivity(activityId, "HOST01");

        assertThat(response.status()).isEqualTo(ActivityStatus.CLOSED);
        verify(activityRepository, never()).save(any());
    }

    @Test
    void closeActivity_invalidHostCode_throws403() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, ActivityCategory.DRINKS);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));

        assertThatThrownBy(() -> activityService.closeActivity(activityId, "WRONG1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));

        assertThatThrownBy(() -> activityService.closeActivity(activityId, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));
    }

    @Test
    void closeActivity_notFound_throws404() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityService.closeActivity(activityId, "HOST01"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND));
    }

    private Activity sampleActivity(UUID id, ActivityStatus status, ActivityCategory category) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setTitle("測試活動");
        activity.setCategory(category);
        activity.setDescription("說明");
        activity.setHostName("小明");
        activity.setHostCode("HOST01");
        activity.setStatus(status);
        activity.setCreatedAt(FIXED_NOW.minusSeconds(3600));
        activity.setUpdatedAt(FIXED_NOW.minusSeconds(3600));
        return activity;
    }
}
