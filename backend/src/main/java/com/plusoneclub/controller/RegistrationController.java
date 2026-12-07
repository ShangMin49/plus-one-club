package com.plusoneclub.controller;

import com.plusoneclub.dto.ConfirmRegistrationRequest;
import com.plusoneclub.dto.CreateRegistrationRequest;
import com.plusoneclub.dto.RegistrationCreatedResponse;
import com.plusoneclub.dto.RegistrationResponse;
import com.plusoneclub.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * 跟團報名 REST API 控制器，對應 OpenAPI Registrations 標籤。
 */
@RestController
@RequestMapping("/api/activities/{activityId}/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping
    public ResponseEntity<RegistrationCreatedResponse> createRegistration(
            @PathVariable UUID activityId,
            @Valid @RequestBody CreateRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.createRegistration(activityId, request));
    }

    @DeleteMapping("/{registrationId}")
    public ResponseEntity<Void> cancelRegistration(
            @PathVariable UUID activityId,
            @PathVariable UUID registrationId,
            @RequestHeader(value = "X-Cancel-Code", required = false) String cancelCode,
            @RequestHeader(value = "X-Host-Code", required = false) String hostCode) {
        registrationService.cancelRegistration(activityId, registrationId, cancelCode, hostCode);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{registrationId}/confirm")
    public ResponseEntity<RegistrationResponse> confirmRegistration(
            @PathVariable UUID activityId,
            @PathVariable UUID registrationId,
            @RequestHeader(value = "X-Host-Code", required = false) String hostCode,
            @Valid @RequestBody ConfirmRegistrationRequest request) {
        return ResponseEntity.ok(
                registrationService.confirmRegistration(activityId, registrationId, hostCode, request));
    }
}
