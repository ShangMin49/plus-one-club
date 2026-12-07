package com.plusoneclub.service;

import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ImageStorageService 的 @TempDir 檔案系統與資安防護單元測試。
 */
class ImageStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeLoadAndDelete_lifecycleSucceeds() throws Exception {
        ImageStorageService storageService = new ImageStorageService(tempDir.toString());
        byte[] content = "hello-image".getBytes();
        MockMultipartFile file = new MockMultipartFile("files", "menu.jpg", "image/jpeg", content);

        String storedName = storageService.store(file, "jpg");
        assertThat(storedName).endsWith(".jpg");
        assertThat(Files.exists(tempDir.resolve(storedName))).isTrue();

        Resource resource = storageService.loadAsResource(storedName);
        assertThat(resource.getContentAsByteArray()).isEqualTo(content);

        storageService.delete(storedName);
        assertThat(Files.exists(tempDir.resolve(storedName))).isFalse();

        // 刪除不存在的檔案不應拋出例外
        storageService.delete(storedName);
    }

    @Test
    void copy_createsIndependentFileAndPreservesExtension() throws Exception {
        ImageStorageService storageService = new ImageStorageService(tempDir.toString());
        byte[] content = "template-menu-bytes".getBytes();
        MockMultipartFile file = new MockMultipartFile("files", "menu.png", "image/png", content);

        String sourceName = storageService.store(file, "png");
        String copiedName = storageService.copy(sourceName);

        assertThat(copiedName).isNotEqualTo(sourceName);
        assertThat(copiedName).endsWith(".png");
        assertThat(Files.readAllBytes(tempDir.resolve(copiedName))).isEqualTo(content);

        // 刪除複製檔不影響來源檔
        storageService.delete(copiedName);
        assertThat(Files.exists(tempDir.resolve(sourceName))).isTrue();
    }

    @Test
    void copy_fileWithoutExtension_fallsBackToBin() throws Exception {
        ImageStorageService storageService = new ImageStorageService(tempDir.toString());
        Files.writeString(tempDir.resolve("noext"), "raw");

        String copiedName = storageService.copy("noext");

        assertThat(copiedName).endsWith(".bin");
        assertThat(Files.exists(tempDir.resolve(copiedName))).isTrue();
    }

    @Test
    void copy_missingSourceFile_throws404ImageNotFound() {
        ImageStorageService storageService = new ImageStorageService(tempDir.toString());

        assertThatThrownBy(() -> storageService.copy("missing.jpg"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));
    }

    @Test
    void loadAsResource_missingFile_throws404ImageNotFound() {
        ImageStorageService storageService = new ImageStorageService(tempDir.toString());

        assertThatThrownBy(() -> storageService.loadAsResource("nonexistent.jpg"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));
    }

    @Test
    void pathTraversalOrInvalidFilename_rejectedWith404ImageNotFound() {
        ImageStorageService storageService = new ImageStorageService(tempDir.toString());

        for (String dangerous : new String[]{null, "", "  ", "../secret.txt", "sub/file.jpg", "sub\\file.jpg"}) {
            assertThatThrownBy(() -> storageService.loadAsResource(dangerous))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.IMAGE_NOT_FOUND));
        }
    }
}
