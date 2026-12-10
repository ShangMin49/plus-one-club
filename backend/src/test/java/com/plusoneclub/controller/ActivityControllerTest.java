package com.plusoneclub.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusoneclub.dto.ActivityCreatedResponse;
import com.plusoneclub.dto.ActivityDetailResponse;
import com.plusoneclub.dto.ActivityImageResponse;
import com.plusoneclub.dto.ActivitySummaryResponse;
import com.plusoneclub.dto.CreateActivityRequest;
import com.plusoneclub.dto.RegistrationResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.exception.GlobalExceptionHandler;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.service.ActivityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ActivityController 的 MockMvc 單元測試。
 */
@WebMvcTest(ActivityController.class)
@Import(GlobalExceptionHandler.class)
class ActivityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ActivityService activityService;

    private static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    @Test
    void listActivities_returnsSummariesWithoutHostCode() throws Exception {
        UUID id = UUID.randomUUID();
        ActivitySummaryResponse summary = new ActivitySummaryResponse(
                id, "週五下午茶：五十嵐", ActivityCategory.DRINKS, "14:30 結單",
                "小明", 20, NOW.plusSeconds(3600), ActivityStatus.OPEN, 5, 2, null, NOW, NOW);

        when(activityService.listActivities(ActivityStatus.OPEN, ActivityCategory.DRINKS))
                .thenReturn(List.of(summary));

        mockMvc.perform(get("/api/activities")
                        .param("status", "OPEN")
                        .param("category", "DRINKS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].title").value("週五下午茶：五十嵐"))
                .andExpect(jsonPath("$[0].currentCount").value(5))
                .andExpect(jsonPath("$[0].imageCount").value(2))
                .andExpect(jsonPath("$[0].hostCode").doesNotExist());
    }

    @Test
    void createActivity_returns201WithHostCode() throws Exception {
        UUID id = UUID.randomUUID();
        CreateActivityRequest request = new CreateActivityRequest(
                "週五羽球臨打", ActivityCategory.BADMINTON, "大安運動中心", "阿哲", 8, NOW.plusSeconds(7200));
        ActivityCreatedResponse response = new ActivityCreatedResponse(
                id, request.title(), request.category(), request.description(),
                request.hostName(), request.maxCapacity(), request.deadline(),
                ActivityStatus.OPEN, 0, 0, null, NOW, NOW, "H3K8M1");

        when(activityService.createActivity(any(CreateActivityRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.hostCode").value("H3K8M1"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.currentCount").value(0));
    }

    @Test
    void createActivity_invalidRequest_returns400WithFieldErrors() throws Exception {
        CreateActivityRequest invalid = new CreateActivityRequest(
                "", null, null, "", 0, null);

        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors.length()").value(4))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void createActivity_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getActivityDetail_returnsDetailWithoutSecretCodes() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        UUID imgId = UUID.randomUUID();
        RegistrationResponse reg = new RegistrationResponse(
                regId, activityId, "小華", 2, "四季春微糖去冰", true, NOW);
        ActivityImageResponse img = new ActivityImageResponse(
                imgId, activityId, "menu.jpg", "image/jpeg", 2048L, 0,
                "/api/activities/" + activityId + "/images/" + imgId, NOW);
        ActivityDetailResponse detail = new ActivityDetailResponse(
                activityId, "週五下午茶", ActivityCategory.DRINKS, "備註",
                "小明", 10, null, ActivityStatus.OPEN, 2, 1, null, NOW, NOW, 2, List.of(reg), List.of(img));

        when(activityService.getActivityDetail(activityId)).thenReturn(detail);

        mockMvc.perform(get("/api/activities/{activityId}", activityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(activityId.toString()))
                .andExpect(jsonPath("$.currentCount").value(2))
                .andExpect(jsonPath("$.imageCount").value(1))
                .andExpect(jsonPath("$.confirmedCount").value(2))
                .andExpect(jsonPath("$.hostCode").doesNotExist())
                .andExpect(jsonPath("$.registrations[0].id").value(regId.toString()))
                .andExpect(jsonPath("$.registrations[0].cancelCode").doesNotExist())
                .andExpect(jsonPath("$.images[0].id").value(imgId.toString()))
                .andExpect(jsonPath("$.images[0].storageFilename").doesNotExist());
    }

    @Test
    void getActivityDetail_notFound_returns404() throws Exception {
        UUID activityId = UUID.randomUUID();
        when(activityService.getActivityDetail(activityId)).thenThrow(ApiException.activityNotFound());

        mockMvc.perform(get("/api/activities/{activityId}", activityId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACTIVITY_NOT_FOUND"));
    }

    @Test
    void getActivityDetail_invalidUuid_returns400() throws Exception {
        mockMvc.perform(get("/api/activities/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void closeActivity_validHostCode_returns200WithoutHostCode() throws Exception {
        UUID activityId = UUID.randomUUID();
        ActivitySummaryResponse closed = new ActivitySummaryResponse(
                activityId, "週五下午茶", ActivityCategory.DRINKS, null,
                "小明", null, null, ActivityStatus.CLOSED, 3, 1, null, NOW, NOW);

        when(activityService.closeActivity(eq(activityId), eq("H3K8M1"))).thenReturn(closed);

        mockMvc.perform(patch("/api/activities/{activityId}/close", activityId)
                        .header("X-Host-Code", "H3K8M1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.hostCode").doesNotExist());
    }

    @Test
    void closeActivity_missingOrInvalidHostCode_returns403() throws Exception {
        UUID activityId = UUID.randomUUID();
        when(activityService.closeActivity(eq(activityId), eq(null)))
                .thenThrow(ApiException.invalidAuthCode());

        mockMvc.perform(patch("/api/activities/{activityId}/close", activityId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));
    }

    @Test
    void createActivity_templateNotFound_returns404() throws Exception {
        UUID templateId = UUID.randomUUID();
        CreateActivityRequest request = new CreateActivityRequest(
                "週五下午茶", ActivityCategory.DRINKS, null, "小明", 20, null, templateId, false);
        when(activityService.createActivity(any(CreateActivityRequest.class)))
                .thenThrow(ApiException.templateNotFound());

        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLATE_NOT_FOUND"));
    }

    @Test
    void createActivity_duplicateOpenActivity_returns409() throws Exception {
        UUID templateId = UUID.randomUUID();
        CreateActivityRequest request = new CreateActivityRequest(
                "週五下午茶", ActivityCategory.DRINKS, null, "小明", 20, null, templateId, false);
        when(activityService.createActivity(any(CreateActivityRequest.class)))
                .thenThrow(ApiException.duplicateOpenActivity());

        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_OPEN_ACTIVITY"));
    }

    @Test
    void mealCategory_createAndList_supportedEndToEnd() throws Exception {
        UUID id = UUID.randomUUID();
        CreateActivityRequest request = new CreateActivityRequest(
                "週三午餐：梁社漢排骨便當", ActivityCategory.MEAL, "11:00 結單", "小明", 15, null);
        ActivityCreatedResponse created = new ActivityCreatedResponse(
                id, request.title(), ActivityCategory.MEAL, request.description(),
                request.hostName(), request.maxCapacity(), null,
                ActivityStatus.OPEN, 0, 0, null, NOW, NOW, "MEAL01");
        ActivitySummaryResponse summary = new ActivitySummaryResponse(
                id, request.title(), ActivityCategory.MEAL, request.description(),
                request.hostName(), request.maxCapacity(), null,
                ActivityStatus.OPEN, 0, 0, null, NOW, NOW);

        when(activityService.createActivity(any(CreateActivityRequest.class))).thenReturn(created);
        when(activityService.listActivities(null, ActivityCategory.MEAL)).thenReturn(List.of(summary));

        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("MEAL"));

        mockMvc.perform(get("/api/activities").param("category", "MEAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("MEAL"));
    }

    @Test
    void corsPreflight_allowsFrontendOrigin() throws Exception {
        mockMvc.perform(options("/api/activities")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
