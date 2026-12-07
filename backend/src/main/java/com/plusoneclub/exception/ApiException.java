package com.plusoneclub.exception;

import com.plusoneclub.dto.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * 商業邏輯與驗證錯誤例外，攜帶 HTTP 狀態碼與 OpenAPI ErrorCode。
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final ErrorCode errorCode;

    public ApiException(HttpStatus status, ErrorCode errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public static ApiException activityNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.ACTIVITY_NOT_FOUND, "找不到指定的活動");
    }

    public static ApiException registrationNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.REGISTRATION_NOT_FOUND, "找不到指定的報名紀錄");
    }

    public static ApiException activityClosed(String message) {
        return new ApiException(HttpStatus.CONFLICT, ErrorCode.ACTIVITY_CLOSED, message);
    }

    public static ApiException capacityExceeded() {
        return new ApiException(HttpStatus.CONFLICT, ErrorCode.CAPACITY_EXCEEDED, "活動名額已滿，無法報名");
    }

    public static ApiException invalidAuthCode() {
        return new ApiException(HttpStatus.FORBIDDEN, ErrorCode.INVALID_AUTH_CODE, "驗證碼缺失或錯誤");
    }
}
