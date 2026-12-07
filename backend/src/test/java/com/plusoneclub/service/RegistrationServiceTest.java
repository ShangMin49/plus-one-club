package com.plusoneclub.service;

import com.plusoneclub.dto.ConfirmRegistrationRequest;
import com.plusoneclub.dto.CreateRegistrationRequest;
import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.dto.RegistrationCreatedResponse;
import com.plusoneclub.dto.RegistrationResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.model.Registration;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RegistrationService 的 Mockito 單元測試。
 */
@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private CodeGenerator codeGenerator;

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T14:00:00Z");

    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        registrationService = new RegistrationService(
                activityRepository, registrationRepository, codeGenerator, fixedClock);
    }

    @Test
    void createRegistration_withinCapacityAndBeforeDeadline_succeeds() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, FIXED_NOW.plusSeconds(3600));
        CreateRegistrationRequest request = new CreateRegistrationRequest(" 小華 ", 3, "微糖去冰");

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.sumQuantityByActivityId(activityId)).thenReturn(7);
        when(codeGenerator.generate()).thenReturn("A7B9C2");
        when(registrationRepository.save(any(Registration.class))).thenAnswer(inv -> {
            Registration reg = inv.getArgument(0);
            reg.setId(regId);
            return reg;
        });

        RegistrationCreatedResponse response = registrationService.createRegistration(activityId, request);

        assertThat(response.id()).isEqualTo(regId);
        assertThat(response.participantName()).isEqualTo("小華");
        assertThat(response.quantity()).isEqualTo(3);
        assertThat(response.cancelCode()).isEqualTo("A7B9C2");
        assertThat(response.confirmed()).isFalse();
    }

    @Test
    void createRegistration_unlimitedCapacity_skipsCapacityCheck() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, null, null);
        CreateRegistrationRequest request = new CreateRegistrationRequest("小美", 5, null);

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(codeGenerator.generate()).thenReturn("B8C1D2");
        when(registrationRepository.save(any(Registration.class))).thenAnswer(inv -> {
            Registration reg = inv.getArgument(0);
            reg.setId(UUID.randomUUID());
            return reg;
        });

        RegistrationCreatedResponse response = registrationService.createRegistration(activityId, request);

        assertThat(response.cancelCode()).isEqualTo("B8C1D2");
        verify(registrationRepository, never()).sumQuantityByActivityId(any());
    }

    @Test
    void createRegistration_activityNotFound_throws404() {
        UUID activityId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationService.createRegistration(
                activityId, new CreateRegistrationRequest("小華", 1, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND));
    }

    @Test
    void createRegistration_activityClosed_throws409ActivityClosed() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.CLOSED, 10, null);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));

        assertThatThrownBy(() -> registrationService.createRegistration(
                activityId, new CreateRegistrationRequest("小華", 1, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.ACTIVITY_CLOSED);
                });
    }

    @Test
    void createRegistration_pastDeadline_throws409ActivityClosed() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, FIXED_NOW.minusSeconds(1));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));

        assertThatThrownBy(() -> registrationService.createRegistration(
                activityId, new CreateRegistrationRequest("小華", 1, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_CLOSED));
    }

    @Test
    void createRegistration_capacityExceeded_throws409CapacityExceeded() {
        UUID activityId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, null);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.sumQuantityByActivityId(activityId)).thenReturn(9);

        assertThatThrownBy(() -> registrationService.createRegistration(
                activityId, new CreateRegistrationRequest("小華", 2, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.CAPACITY_EXCEEDED);
                });
    }

    @Test
    void cancelRegistration_participantOnOpenActivity_deletes() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, null);
        Registration reg = sampleRegistration(regId, activity, "CAN123");

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.of(reg));

        registrationService.cancelRegistration(activityId, regId, "CAN123", null);

        verify(registrationRepository).delete(reg);
    }

    @Test
    void cancelRegistration_hostOnClosedActivity_deletes() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.CLOSED, 10, null);
        Registration reg = sampleRegistration(regId, activity, "CAN123");

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.of(reg));

        registrationService.cancelRegistration(activityId, regId, null, "HOST01");

        verify(registrationRepository).delete(reg);
    }

    @Test
    void cancelRegistration_participantOnClosedActivity_throws409ActivityClosed() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.CLOSED, 10, null);
        Registration reg = sampleRegistration(regId, activity, "CAN123");

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.of(reg));

        assertThatThrownBy(() -> registrationService.cancelRegistration(activityId, regId, "CAN123", null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_CLOSED));
    }

    @Test
    void cancelRegistration_invalidOrMissingAuthCode_throws403() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, null);
        Registration reg = sampleRegistration(regId, activity, "CAN123");

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.of(reg));

        assertThatThrownBy(() -> registrationService.cancelRegistration(activityId, regId, null, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));

        assertThatThrownBy(() -> registrationService.cancelRegistration(activityId, regId, "BAD111", "BAD222"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));
    }

    @Test
    void cancelRegistration_activityOrRegistrationNotFound_throws404() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationService.cancelRegistration(activityId, regId, "CAN123", null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND));

        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, null);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationService.cancelRegistration(activityId, regId, "CAN123", null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.REGISTRATION_NOT_FOUND));
    }

    @Test
    void confirmRegistration_validHostOnClosedActivity_togglesConfirmed() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.CLOSED, 10, null);
        Registration reg = sampleRegistration(regId, activity, "CAN123");

        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.of(reg));
        when(registrationRepository.save(any(Registration.class))).thenAnswer(inv -> inv.getArgument(0));

        RegistrationResponse response = registrationService.confirmRegistration(
                activityId, regId, "HOST01", new ConfirmRegistrationRequest(true));

        assertThat(response.confirmed()).isTrue();
        verify(registrationRepository).save(reg);
    }

    @Test
    void confirmRegistration_invalidHostCode_throws403() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, null);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));

        assertThatThrownBy(() -> registrationService.confirmRegistration(
                activityId, regId, "WRONG1", new ConfirmRegistrationRequest(true)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));

        assertThatThrownBy(() -> registrationService.confirmRegistration(
                activityId, regId, null, new ConfirmRegistrationRequest(true)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_AUTH_CODE));
    }

    @Test
    void confirmRegistration_notFound_throws404() {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationService.confirmRegistration(
                activityId, regId, "HOST01", new ConfirmRegistrationRequest(true)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACTIVITY_NOT_FOUND));

        Activity activity = sampleActivity(activityId, ActivityStatus.OPEN, 10, null);
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(registrationRepository.findByIdAndActivityId(regId, activityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationService.confirmRegistration(
                activityId, regId, "HOST01", new ConfirmRegistrationRequest(true)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.REGISTRATION_NOT_FOUND));
    }

    private Activity sampleActivity(UUID id, ActivityStatus status, Integer maxCapacity, Instant deadline) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setTitle("測試活動");
        activity.setCategory(ActivityCategory.DRINKS);
        activity.setHostName("小明");
        activity.setHostCode("HOST01");
        activity.setMaxCapacity(maxCapacity);
        activity.setDeadline(deadline);
        activity.setStatus(status);
        activity.setCreatedAt(FIXED_NOW.minusSeconds(3600));
        activity.setUpdatedAt(FIXED_NOW.minusSeconds(3600));
        return activity;
    }

    private Registration sampleRegistration(UUID id, Activity activity, String cancelCode) {
        Registration reg = new Registration();
        reg.setId(id);
        reg.setActivity(activity);
        reg.setParticipantName("小華");
        reg.setQuantity(1);
        reg.setConfirmed(false);
        reg.setCancelCode(cancelCode);
        reg.setCreatedAt(FIXED_NOW);
        return reg;
    }
}
