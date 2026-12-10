package com.plusoneclub.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusoneclub.dto.ActivityTemplateCreatedResponse;
import com.plusoneclub.dto.ActivityTemplateResponse;
import com.plusoneclub.dto.CreateTemplateRequest;
import com.plusoneclub.dto.TemplateConfigResponse;
import com.plusoneclub.dto.TemplateImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.exception.GlobalExceptionHandler;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.TemplateCreationMode;
import com.plusoneclub.service.TemplateService;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TemplateController 的 MockMvc 單元測試。
 */
@WebMvcTest(TemplateController.class)
@Import(GlobalExceptionHandler.class)
class TemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TemplateService templateService;

    private static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    @Test
    void getTemplateConfig_returnsCreationMode() throws Exception {
        when(templateService.getConfig()).thenReturn(new TemplateConfigResponse(TemplateCreationMode.ADMIN_ONLY));

        mockMvc.perform(get("/api/templates/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creationMode").value("ADMIN_ONLY"));
    }

    @Test
    void listTemplates_returnsListWithoutManageCodeOrStorageFilename() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID activeActivityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        TemplateImageResponse img = new TemplateImageResponse(
                imageId, templateId, "50lan.jpg", "image/jpeg", 4096L, 0,
                "/api/templates/" + templateId + "/images/" + imageId, NOW);
        ActivityTemplateResponse response = new ActivityTemplateResponse(
                templateId, "五十嵐飲料團", "週五下午茶：五十嵐", ActivityCategory.DRINKS,
                "14:30 結單", 20, activeActivityId, List.of(img), NOW, NOW);

        when(templateService.listTemplates(ActivityCategory.DRINKS)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/templates").param("category", "DRINKS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(templateId.toString()))
                .andExpect(jsonPath("$[0].name").value("五十嵐飲料團"))
                .andExpect(jsonPath("$[0].activeActivityId").value(activeActivityId.toString()))
                .andExpect(jsonPath("$[0].manageCode").doesNotExist())
                .andExpect(jsonPath("$[0].images[0].id").value(imageId.toString()))
                .andExpect(jsonPath("$[0].images[0].storageFilename").doesNotExist());
    }

    @Test
    void createTemplate_validRequest_returns201WithManageCodeInOpenMode() throws Exception {
        UUID templateId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                "五十嵐飲料團", "週五下午茶：五十嵐", ActivityCategory.DRINKS, "請備註甜度冰塊", 20);
        ActivityTemplateCreatedResponse response = new ActivityTemplateCreatedResponse(
                templateId, request.name(), request.title(), request.category(), request.description(),
                request.defaultMaxCapacity(), null, List.of(), NOW, NOW, "T9P4K2");

        when(templateService.createTemplate(any(CreateTemplateRequest.class), eq("ADMIN123")))
                .thenReturn(response);

        mockMvc.perform(post("/api/templates")
                        .header("X-Admin-Code", "ADMIN123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(templateId.toString()))
                .andExpect(jsonPath("$.name").value("五十嵐飲料團"))
                .andExpect(jsonPath("$.manageCode").value("T9P4K2"))
                .andExpect(jsonPath("$.images").isArray());
    }

    @Test
    void createTemplate_invalidRequest_returns400WithFieldErrors() throws Exception {
        CreateTemplateRequest invalid = new CreateTemplateRequest("", "", null, null, 0);

        mockMvc.perform(post("/api/templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors.length()").value(4));
    }

    @Test
    void createTemplate_invalidAdminCode_returns403() throws Exception {
        CreateTemplateRequest request = new CreateTemplateRequest(
                "五十嵐飲料團", "週五下午茶", ActivityCategory.DRINKS, null, null);
        when(templateService.createTemplate(any(CreateTemplateRequest.class), eq("WRONG")))
                .thenThrow(ApiException.invalidAdminCode());

        mockMvc.perform(post("/api/templates")
                        .header("X-Admin-Code", "WRONG")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_ADMIN_CODE"));
    }

    @Test
    void getTemplate_found_returns200WithoutManageCode() throws Exception {
        UUID templateId = UUID.randomUUID();
        ActivityTemplateResponse response = new ActivityTemplateResponse(
                templateId, "五十嵐飲料團", "週五下午茶", ActivityCategory.DRINKS,
                "說明", 15, null, List.of(), NOW, NOW);

        when(templateService.getTemplate(templateId)).thenReturn(response);

        mockMvc.perform(get("/api/templates/{templateId}", templateId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(templateId.toString()))
                .andExpect(jsonPath("$.name").value("五十嵐飲料團"))
                .andExpect(jsonPath("$.manageCode").doesNotExist());
    }

    @Test
    void getTemplate_notFound_returns404() throws Exception {
        UUID templateId = UUID.randomUUID();
        when(templateService.getTemplate(templateId)).thenThrow(ApiException.templateNotFound());

        mockMvc.perform(get("/api/templates/{templateId}", templateId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLATE_NOT_FOUND"));
    }

    @Test
    void updateTemplate_validCode_returns200WithoutManageCode() throws Exception {
        UUID templateId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                "迷客夏飲料團", "週五下午茶：迷客夏", ActivityCategory.DRINKS, "更新說明", 30);
        ActivityTemplateResponse response = new ActivityTemplateResponse(
                templateId, request.name(), request.title(), request.category(), request.description(),
                request.defaultMaxCapacity(), null, List.of(), NOW, NOW);

        when(templateService.updateTemplate(eq(templateId), any(CreateTemplateRequest.class), eq(null), eq("T9P4K2")))
                .thenReturn(response);

        mockMvc.perform(put("/api/templates/{templateId}", templateId)
                        .header("X-Template-Code", "T9P4K2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("迷客夏飲料團"))
                .andExpect(jsonPath("$.defaultMaxCapacity").value(30))
                .andExpect(jsonPath("$.manageCode").doesNotExist());
    }

    @Test
    void updateTemplate_invalidAuth_returns403() throws Exception {
        UUID templateId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                "迷客夏飲料團", "週五下午茶", ActivityCategory.DRINKS, null, null);
        when(templateService.updateTemplate(eq(templateId), any(CreateTemplateRequest.class), eq(null), eq("WRONG")))
                .thenThrow(ApiException.invalidAuthCode());

        mockMvc.perform(put("/api/templates/{templateId}", templateId)
                        .header("X-Template-Code", "WRONG")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));
    }

    @Test
    void deleteTemplate_validAdminCode_returns204() throws Exception {
        UUID templateId = UUID.randomUUID();
        doNothing().when(templateService).deleteTemplate(templateId, "ADMIN123", null);

        mockMvc.perform(delete("/api/templates/{templateId}", templateId)
                        .header("X-Admin-Code", "ADMIN123"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteTemplate_notFound_returns404() throws Exception {
        UUID templateId = UUID.randomUUID();
        doThrow(ApiException.templateNotFound())
                .when(templateService).deleteTemplate(templateId, "ADMIN123", null);

        mockMvc.perform(delete("/api/templates/{templateId}", templateId)
                        .header("X-Admin-Code", "ADMIN123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLATE_NOT_FOUND"));
    }

    @Test
    void mealCategory_listAndCreateTemplate_supported() throws Exception {
        UUID templateId = UUID.randomUUID();
        CreateTemplateRequest request = new CreateTemplateRequest(
                "梁社漢便當團", "週三午餐：梁社漢排骨", ActivityCategory.MEAL, "11:00 結單", 20);
        ActivityTemplateCreatedResponse created = new ActivityTemplateCreatedResponse(
                templateId, request.name(), request.title(), ActivityCategory.MEAL, request.description(),
                request.defaultMaxCapacity(), null, List.of(), NOW, NOW, null);
        ActivityTemplateResponse listed = new ActivityTemplateResponse(
                templateId, request.name(), request.title(), ActivityCategory.MEAL, request.description(),
                request.defaultMaxCapacity(), null, List.of(), NOW, NOW);

        when(templateService.createTemplate(any(CreateTemplateRequest.class), eq("ADMIN123")))
                .thenReturn(created);
        when(templateService.listTemplates(ActivityCategory.MEAL)).thenReturn(List.of(listed));

        mockMvc.perform(post("/api/templates")
                        .header("X-Admin-Code", "ADMIN123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("MEAL"));

        mockMvc.perform(get("/api/templates").param("category", "MEAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("MEAL"));
    }
}
