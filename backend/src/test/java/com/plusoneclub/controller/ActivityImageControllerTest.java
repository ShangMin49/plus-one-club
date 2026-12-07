package com.plusoneclub.controller;

import com.plusoneclub.dto.ActivityImageResponse;
import com.plusoneclub.exception.ApiException;
import com.plusoneclub.exception.GlobalExceptionHandler;
import com.plusoneclub.service.ActivityImageService;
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
 * ActivityImageController 的 MockMvc 單元測試。
 */
@WebMvcTest(ActivityImageController.class)
@Import(GlobalExceptionHandler.class)
class ActivityImageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ActivityImageService activityImageService;

    private static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    @Test
    void uploadImages_validRequest_returns201WithoutStorageFilename() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "50lan-menu.jpg", MediaType.IMAGE_JPEG_VALUE, "fake-jpeg".getBytes());

        ActivityImageResponse response = new ActivityImageResponse(
                imageId, activityId, "50lan-menu.jpg", "image/jpeg", 9L, 0,
                "/api/activities/" + activityId + "/images/" + imageId, NOW);

        when(activityImageService.uploadImages(eq(activityId), eq("H3K8M1"), any()))
                .thenReturn(List.of(response));

        mockMvc.perform(multipart("/api/activities/{activityId}/images", activityId)
                        .file(file)
                        .header("X-Host-Code", "H3K8M1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").value(imageId.toString()))
                .andExpect(jsonPath("$[0].activityId").value(activityId.toString()))
                .andExpect(jsonPath("$[0].originalFilename").value("50lan-menu.jpg"))
                .andExpect(jsonPath("$[0].url").value("/api/activities/" + activityId + "/images/" + imageId))
                .andExpect(jsonPath("$[0].storageFilename").doesNotExist());
    }

    @Test
    void uploadImages_invalidHostCode_returns403() throws Exception {
        UUID activityId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "menu.png", MediaType.IMAGE_PNG_VALUE, "png".getBytes());

        when(activityImageService.uploadImages(eq(activityId), eq("WRONG1"), any()))
                .thenThrow(ApiException.invalidAuthCode());

        mockMvc.perform(multipart("/api/activities/{activityId}/images", activityId)
                        .file(file)
                        .header("X-Host-Code", "WRONG1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));
    }

    @Test
    void uploadImages_limitExceeded_returns400() throws Exception {
        UUID activityId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "menu.png", MediaType.IMAGE_PNG_VALUE, "png".getBytes());

        when(activityImageService.uploadImages(eq(activityId), eq("H3K8M1"), any()))
                .thenThrow(ApiException.imageLimitExceeded());

        mockMvc.perform(multipart("/api/activities/{activityId}/images", activityId)
                        .file(file)
                        .header("X-Host-Code", "H3K8M1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IMAGE_LIMIT_EXCEEDED"));
    }

    @Test
    void uploadImages_fileTooLarge_returns413() throws Exception {
        UUID activityId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "files", "huge.jpg", MediaType.IMAGE_JPEG_VALUE, "bytes".getBytes());

        when(activityImageService.uploadImages(eq(activityId), eq("H3K8M1"), any()))
                .thenThrow(ApiException.fileTooLarge());

        mockMvc.perform(multipart("/api/activities/{activityId}/images", activityId)
                        .file(file)
                        .header("X-Host-Code", "H3K8M1"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }

    @Test
    void getImage_found_streamsBinaryWithCacheControl() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        byte[] bytes = "image-binary-content".getBytes();
        ActivityImageService.ImageContent content = new ActivityImageService.ImageContent(
                new ByteArrayResource(bytes), "image/png", bytes.length);

        when(activityImageService.getImageContent(activityId, imageId)).thenReturn(content);

        mockMvc.perform(get("/api/activities/{activityId}/images/{imageId}", activityId, imageId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Cache-Control", "max-age=86400, public"))
                .andExpect(content().bytes(bytes));
    }

    @Test
    void getImage_notFound_returns404() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        when(activityImageService.getImageContent(activityId, imageId))
                .thenThrow(ApiException.imageNotFound());

        mockMvc.perform(get("/api/activities/{activityId}/images/{imageId}", activityId, imageId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("IMAGE_NOT_FOUND"));
    }

    @Test
    void deleteImage_validHostCode_returns204() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        doNothing().when(activityImageService).deleteImage(activityId, imageId, "H3K8M1");

        mockMvc.perform(delete("/api/activities/{activityId}/images/{imageId}", activityId, imageId)
                        .header("X-Host-Code", "H3K8M1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteImage_invalidHostCode_returns403() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        doThrow(ApiException.invalidAuthCode())
                .when(activityImageService).deleteImage(activityId, imageId, null);

        mockMvc.perform(delete("/api/activities/{activityId}/images/{imageId}", activityId, imageId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));
    }

    @Test
    void deleteImage_notFound_returns404() throws Exception {
        UUID activityId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        doThrow(ApiException.imageNotFound())
                .when(activityImageService).deleteImage(activityId, imageId, "H3K8M1");

        mockMvc.perform(delete("/api/activities/{activityId}/images/{imageId}", activityId, imageId)
                        .header("X-Host-Code", "H3K8M1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("IMAGE_NOT_FOUND"));
    }
}
