package com.plusoneclub.service;

import com.plusoneclub.dto.ConfirmRegistrationRequest;
import com.plusoneclub.dto.CreateRegistrationRequest;
import com.plusoneclub.dto.RegistrationCreatedResponse;
import com.plusoneclub.dto.RegistrationResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.model.Registration;
import com.plusoneclub.repository.ActivityRepository;
import com.plusoneclub.repository.RegistrationRepository;
import com.plusoneclub.util.CodeGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * 跟團報名商業邏輯服務。
 */
@Service
public class RegistrationService {

    private final ActivityRepository activityRepository;
    private final RegistrationRepository registrationRepository;
    private final CodeGenerator codeGenerator;
    private final Clock clock;

    public RegistrationService(
            ActivityRepository activityRepository,
            RegistrationRepository registrationRepository,
            CodeGenerator codeGenerator,
            Clock clock) {
        this.activityRepository = activityRepository;
        this.registrationRepository = registrationRepository;
        this.codeGenerator = codeGenerator;
        this.clock = clock;
    }

    /**
     * 報名 +1，檢核活動狀態、截止時間與名額上限，並產生一次性 6 碼取消碼。
     */
    @Transactional
    public RegistrationCreatedResponse createRegistration(UUID activityId, CreateRegistrationRequest request) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        Instant now = Instant.now(clock);
        if (activity.getStatus() == ActivityStatus.CLOSED) {
            throw ApiException.activityClosed("活動已關閉，無法報名");
        }
        if (activity.getDeadline() != null && now.isAfter(activity.getDeadline())) {
            throw ApiException.activityClosed("活動已超過報名截止時間，無法報名");
        }

        if (activity.getMaxCapacity() != null) {
            int currentCount = registrationRepository.sumQuantityByActivityId(activityId);
            if (currentCount + request.quantity() > activity.getMaxCapacity()) {
                throw ApiException.capacityExceeded();
            }
        }

        Registration registration = new Registration();
        registration.setActivity(activity);
        registration.setParticipantName(request.participantName().trim());
        registration.setQuantity(request.quantity());
        registration.setNote(request.note());
        registration.setConfirmed(false);
        registration.setCancelCode(codeGenerator.generate());
        registration.setCreatedAt(now);

        Registration saved = registrationRepository.save(registration);
        return RegistrationCreatedResponse.from(saved);
    }

    /**
     * 取消 +1 報名。
     * 團主於任何狀態皆可移除；參加者僅可於活動 OPEN 狀態下憑 cancelCode 自行取消。
     */
    @Transactional
    public void cancelRegistration(UUID activityId, UUID registrationId, String cancelCode, String hostCode) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        Registration registration = registrationRepository.findByIdAndActivityId(registrationId, activityId)
                .orElseThrow(ApiException::registrationNotFound);

        boolean isHost = hostCode != null && activity.getHostCode().equals(hostCode);
        boolean isParticipant = cancelCode != null && registration.getCancelCode().equals(cancelCode);

        if (!isHost && !isParticipant) {
            throw ApiException.invalidAuthCode();
        }

        if (!isHost && activity.getStatus() == ActivityStatus.CLOSED) {
            throw ApiException.activityClosed("活動已關閉，一般參加者不可自行取消報名");
        }

        registrationRepository.delete(registration);
    }

    /**
     * 團主確認或取消確認單筆報名紀錄（活動關閉後仍可操作）。
     */
    @Transactional
    public RegistrationResponse confirmRegistration(
            UUID activityId,
            UUID registrationId,
            String hostCode,
            ConfirmRegistrationRequest request) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(ApiException::activityNotFound);

        if (hostCode == null || !activity.getHostCode().equals(hostCode)) {
            throw ApiException.invalidAuthCode();
        }

        Registration registration = registrationRepository.findByIdAndActivityId(registrationId, activityId)
                .orElseThrow(ApiException::registrationNotFound);

        registration.setConfirmed(request.confirmed());
        Registration saved = registrationRepository.save(registration);
        return RegistrationResponse.from(saved);
    }
}
