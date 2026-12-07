package com.plusoneclub.controller;

import com.plusoneclub.dto.TemplateImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.exception.GlobalExceptionHandler;
import com.plusoneclub.service.ActivityImageService;
import com.plusoneclub.service.TemplateImageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TemplateImageController 的 MockMvc 單元測試。
 */
@WebMvcTest(TemplateImageController.class)
@Import(GlobalExceptionHandler.class)
class TemplateImageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TemplateImageService templateImageService;

    private static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    @Test
    void uploadImages_validRequest_returns201WithoutStorageFilename() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "50lan-menu.jpg", MediaType.IMAGE_JPEG_VALUE, "fake-jpeg".getBytes());

        TemplateImageResponse response = new TemplateImageResponse(
                imageId, templateId, "50lan-menu.jpg", "image/jpeg", 9L, 0,
                "/api/templates/" + templateId + "/images/" + imageId, NOW);

        when(templateImageService.uploadImages(eq(templateId), eq("ADMIN123"), eq(null), any()))
                .thenReturn(List.of(response));

        mockMvc.perform(multipart("/api/templates/{templateId}/images", templateId)
                        .file(file)
                        .header("X-Admin-Code", "ADMIN123"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").value(imageId.toString()))
                .andExpect(jsonPath("$[0].templateId").value(templateId.toString()))
                .andExpect(jsonPath("$[0].originalFilename").value("50lan-menu.jpg"))
                .andExpect(jsonPath("$[0].url").value("/api/templates/" + templateId + "/images/" + imageId))
                .andExpect(jsonPath("$[0].storageFilename").doesNotExist());
    }

    @Test
    void uploadImages_invalidAuth_returns403() throws Exception {
        UUID templateId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "menu.png", MediaType.IMAGE_PNG_VALUE, "png".getBytes());

        when(templateImageService.uploadImages(eq(templateId), eq(null), eq("WRONG1"), any()))
                .thenThrow(ApiException.invalidAuthCode());

        mockMvc.perform(multipart("/api/templates/{templateId}/images", templateId)
                        .file(file)
                        .header("X-Template-Code", "WRONG1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));
    }

    @Test
    void uploadImages_limitExceeded_returns400() throws Exception {
        UUID templateId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "menu.png", MediaType.IMAGE_PNG_VALUE, "png".getBytes());

        when(templateImageService.uploadImages(eq(templateId), eq("ADMIN123"), eq(null), any()))
                .thenThrow(ApiException.imageLimitExceeded());

        mockMvc.perform(multipart("/api/templates/{templateId}/images", templateId)
                        .file(file)
                        .header("X-Admin-Code", "ADMIN123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IMAGE_LIMIT_EXCEEDED"));
    }

    @Test
    void uploadImages_fileTooLarge_returns413() throws Exception {
        UUID templateId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "huge.jpg", MediaType.IMAGE_JPEG_VALUE, "bytes".getBytes());

        when(templateImageService.uploadImages(eq(templateId), eq("ADMIN123"), eq(null), any()))
                .thenThrow(ApiException.fileTooLarge());

        mockMvc.perform(multipart("/api/templates/{templateId}/images", templateId)
                        .file(file)
                        .header("X-Admin-Code", "ADMIN123"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }

    @Test
    void getImage_found_streamsBinaryWithCacheControl() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        byte[] bytes = "template-image-bytes".getBytes();
        ActivityImageService.ImageContent content = new ActivityImageService.ImageContent(
                new ByteArrayResource(bytes), "image/webp", bytes.length);

        when(templateImageService.getImageContent(templateId, imageId)).thenReturn(content);

        mockMvc.perform(get("/api/templates/{templateId}/images/{imageId}", templateId, imageId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/webp"))
                .andExpect(header().string("Cache-Control", "max-age=86400, public"))
                .andExpect(content().bytes(bytes));
    }

    @Test
    void getImage_notFound_returns404() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        when(templateImageService.getImageContent(templateId, imageId))
                .thenThrow(ApiException.imageNotFound());

        mockMvc.perform(get("/api/templates/{templateId}/images/{imageId}", templateId, imageId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("IMAGE_NOT_FOUND"));
    }

    @Test
    void deleteImage_validTemplateCode_returns204() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        doNothing().when(templateImageService).deleteImage(templateId, imageId, null, "T9P4K2");

        mockMvc.perform(delete("/api/templates/{templateId}/images/{imageId}", templateId, imageId)
                        .header("X-Template-Code", "T9P4K2"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteImage_invalidAdminCode_returns403() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        doThrow(ApiException.invalidAdminCode())
                .when(templateImageService).deleteImage(templateId, imageId, "BAD", null);

        mockMvc.perform(delete("/api/templates/{templateId}/images/{imageId}", templateId, imageId)
                        .header("X-Admin-Code", "BAD"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_ADMIN_CODE"));
    }

    @Test
    void deleteImage_notFound_returns404() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        doThrow(ApiException.imageNotFound())
                .when(templateImageService).deleteImage(templateId, imageId, "ADMIN123", null);

        mockMvc.perform(delete("/api/templates/{templateId}/images/{imageId}", templateId, imageId)
                        .header("X-Admin-Code", "ADMIN123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("IMAGE_NOT_FOUND"));
    }
}
