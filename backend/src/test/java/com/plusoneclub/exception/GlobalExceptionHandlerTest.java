package com.plusoneclub.exception;

import com.plusoneclub.dto.ErrorCode;
import com.plusoneclub.dto.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GlobalExceptionHandler 單元測試。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleMissingAuthHeader_returns403InvalidAuthCode() throws Exception {
        MethodParameter param = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("dummyMethod", String.class), 0);
        MissingRequestHeaderException hostEx = new MissingRequestHeaderException("X-Host-Code", param);
        MissingRequestHeaderException cancelEx = new MissingRequestHeaderException("X-Cancel-Code", param);

        ResponseEntity<ErrorResponse> hostRes = handler.handleMissingHeader(hostEx);
        ResponseEntity<ErrorResponse> cancelRes = handler.handleMissingHeader(cancelEx);

        assertThat(hostRes.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(hostRes.getBody().code()).isEqualTo(ErrorCode.INVALID_AUTH_CODE);
        assertThat(cancelRes.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(cancelRes.getBody().code()).isEqualTo(ErrorCode.INVALID_AUTH_CODE);
    }

    @Test
    void handleMissingOtherHeader_returns400ValidationError() throws Exception {
        MethodParameter param = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("dummyMethod", String.class), 0);
        MissingRequestHeaderException otherEx = new MissingRequestHeaderException("X-Custom", param);

        ResponseEntity<ErrorResponse> res = handler.handleMissingHeader(otherEx);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().code()).isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    void handleConstraintViolation_returns400ValidationError() {
        ConstraintViolationException ex = new ConstraintViolationException("invalid", Set.of());

        ResponseEntity<ErrorResponse> res = handler.handleConstraintViolation(ex);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().code()).isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    void handleMaxUploadSizeExceeded_returns413FileTooLarge() {
        ResponseEntity<ErrorResponse> res = handler.handleMaxUploadSizeExceeded(
                new MaxUploadSizeExceededException(5L * 1024 * 1024));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(res.getBody().code()).isEqualTo(ErrorCode.FILE_TOO_LARGE);
    }

    @Test
    void handleMissingPart_returns400InvalidImageFile() {
        ResponseEntity<ErrorResponse> res = handler.handleMissingPart(
                new MissingServletRequestPartException("files"));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().code()).isEqualTo(ErrorCode.INVALID_IMAGE_FILE);
    }

    @Test
    void handleUnexpected_returns500InternalError() {
        ResponseEntity<ErrorResponse> res = handler.handleUnexpected(new RuntimeException("boom"));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody().code()).isEqualTo(ErrorCode.INTERNAL_ERROR);
    }

    @SuppressWarnings("unused")
    private void dummyMethod(String header) {
    }
}
