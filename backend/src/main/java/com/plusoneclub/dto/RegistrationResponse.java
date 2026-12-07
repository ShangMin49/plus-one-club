package com.plusoneclub.dto;

import com.plusoneclub.model.Registration;

import java.time.Instant;
import java.util.UUID;

/**
 * 報名紀錄回應 DTO，對應 OpenAPI Registration。
 * 嚴禁包含 cancelCode。
 */
public record RegistrationResponse(
        UUID id,
        UUID activityId,
        String participantName,
        int quantity,
        String note,
        boolean confirmed,
        Instant createdAt
) {

    public static RegistrationResponse from(Registration registration) {
        return new RegistrationResponse(
                registration.getId(),
                registration.getActivity().getId(),
                registration.getParticipantName(),
                registration.getQuantity(),
                registration.getNote(),
                registration.isConfirmed(),
                registration.getCreatedAt()
        );
    }
}
