package com.plusoneclub.dto;

import com.plusoneclub.model.Registration;

import java.time.Instant;
import java.util.UUID;

/**
 * 報名成功回應 DTO，對應 OpenAPI RegistrationCreatedResponse。
 * 僅於報名成功時一次性回傳 cancelCode。
 */
public record RegistrationCreatedResponse(
        UUID id,
        UUID activityId,
        String participantName,
        int quantity,
        String note,
        boolean confirmed,
        Instant createdAt,
        String cancelCode
) {

    public static RegistrationCreatedResponse from(Registration registration) {
        return new RegistrationCreatedResponse(
                registration.getId(),
                registration.getActivity().getId(),
                registration.getParticipantName(),
                registration.getQuantity(),
                registration.getNote(),
                registration.isConfirmed(),
                registration.getCreatedAt(),
                registration.getCancelCode()
        );
    }
}
