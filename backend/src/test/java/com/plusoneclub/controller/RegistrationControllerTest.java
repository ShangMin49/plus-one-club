package com.plusoneclub.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusoneclub.dto.ConfirmRegistrationRequest;
import com.plusoneclub.dto.CreateRegistrationRequest;
import com.plusoneclub.dto.RegistrationCreatedResponse;
import com.plusoneclub.dto.RegistrationResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.exception.GlobalExceptionHandler;
import com.plusoneclub.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RegistrationController 的 MockMvc 單元測試。
 */
@WebMvcTest(RegistrationController.class)
@Import(GlobalExceptionHandler.class)
class RegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RegistrationService registrationService;

    private static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    @Test
    void createRegistration_returns201WithCancelCode() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        CreateRegistrationRequest request = new CreateRegistrationRequest("小華", 2, "四季春微糖去冰");
        RegistrationCreatedResponse response = new RegistrationCreatedResponse(
                regId, activityId, "小華", 2, "四季春微糖去冰", false, NOW, "A7B9C2");

        when(registrationService.createRegistration(eq(activityId), any(CreateRegistrationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/activities/{activityId}/registrations", activityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(regId.toString()))
                .andExpect(jsonPath("$.activityId").value(activityId.toString()))
                .andExpect(jsonPath("$.cancelCode").value("A7B9C2"))
                .andExpect(jsonPath("$.confirmed").value(false));
    }

    @Test
    void createRegistration_invalidQuantity_returns400() throws Exception {
        UUID activityId = UUID.randomUUID();
        CreateRegistrationRequest invalid = new CreateRegistrationRequest("小華", 0, null);

        mockMvc.perform(post("/api/activities/{activityId}/registrations", activityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("quantity"));
    }

    @Test
    void createRegistration_capacityExceeded_returns409() throws Exception {
        UUID activityId = UUID.randomUUID();
        CreateRegistrationRequest request = new CreateRegistrationRequest("小華", 5, null);

        when(registrationService.createRegistration(eq(activityId), any(CreateRegistrationRequest.class)))
                .thenThrow(ApiException.capacityExceeded());

        mockMvc.perform(post("/api/activities/{activityId}/registrations", activityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAPACITY_EXCEEDED"));
    }

    @Test
    void createRegistration_activityClosed_returns409() throws Exception {
        UUID activityId = UUID.randomUUID();
        CreateRegistrationRequest request = new CreateRegistrationRequest("小華", 1, null);

        when(registrationService.createRegistration(eq(activityId), any(CreateRegistrationRequest.class)))
                .thenThrow(ApiException.activityClosed("活動已關閉，無法報名"));

        mockMvc.perform(post("/api/activities/{activityId}/registrations", activityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACTIVITY_CLOSED"));
    }

    @Test
    void cancelRegistration_withCancelCode_returns204() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        doNothing().when(registrationService).cancelRegistration(activityId, regId, "A7B9C2", null);

        mockMvc.perform(delete("/api/activities/{activityId}/registrations/{registrationId}", activityId, regId)
                        .header("X-Cancel-Code", "A7B9C2"))
                .andExpect(status().isNoContent());
    }

    @Test
    void cancelRegistration_invalidAuthCode_returns403() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        doThrow(ApiException.invalidAuthCode())
                .when(registrationService).cancelRegistration(activityId, regId, "WRONG1", null);

        mockMvc.perform(delete("/api/activities/{activityId}/registrations/{registrationId}", activityId, regId)
                        .header("X-Cancel-Code", "WRONG1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));
    }

    @Test
    void cancelRegistration_closedActivityByParticipant_returns409() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        doThrow(ApiException.activityClosed("活動已關閉，一般參加者不可自行取消報名"))
                .when(registrationService).cancelRegistration(activityId, regId, "A7B9C2", null);

        mockMvc.perform(delete("/api/activities/{activityId}/registrations/{registrationId}", activityId, regId)
                        .header("X-Cancel-Code", "A7B9C2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACTIVITY_CLOSED"));
    }

    @Test
    void confirmRegistration_validHostCode_returns200WithoutCancelCode() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        ConfirmRegistrationRequest request = new ConfirmRegistrationRequest(true);
        RegistrationResponse response = new RegistrationResponse(
                regId, activityId, "小華", 1, "去冰", true, NOW);

        when(registrationService.confirmRegistration(
                eq(activityId), eq(regId), eq("H3K8M1"), any(ConfirmRegistrationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/api/activities/{activityId}/registrations/{registrationId}/confirm",
                        activityId, regId)
                        .header("X-Host-Code", "H3K8M1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(true))
                .andExpect(jsonPath("$.cancelCode").doesNotExist());
    }

    @Test
    void confirmRegistration_nullConfirmed_returns400() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();

        mockMvc.perform(patch("/api/activities/{activityId}/registrations/{registrationId}/confirm",
                        activityId, regId)
                        .header("X-Host-Code", "H3K8M1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void confirmRegistration_notFound_returns404() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();

        when(registrationService.confirmRegistration(
                eq(activityId), eq(regId), eq("H3K8M1"), any(ConfirmRegistrationRequest.class)))
                .thenThrow(ApiException.registrationNotFound());

        mockMvc.perform(patch("/api/activities/{activityId}/registrations/{registrationId}/confirm",
                        activityId, regId)
                        .header("X-Host-Code", "H3K8M1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmRegistrationRequest(true))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REGISTRATION_NOT_FOUND"));
    }
}
