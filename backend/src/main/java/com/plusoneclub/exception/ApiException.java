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

    public static ApiException imageNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.IMAGE_NOT_FOUND, "找不到指定的活動圖片");
    }

    public static ApiException invalidImageFile(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_IMAGE_FILE, message);
    }

    public static ApiException imageLimitExceeded() {
        return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.IMAGE_LIMIT_EXCEEDED, "單一活動最多只能上傳 5 張圖片");
    }

    public static ApiException fileTooLarge() {
        return new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, ErrorCode.FILE_TOO_LARGE, "單張圖片大小不可超過 5 MB");
    }

    public static ApiException templateNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.TEMPLATE_NOT_FOUND, "找不到指定的團購範本");
    }

    public static ApiException duplicateOpenActivity() {
        return new ApiException(
                HttpStatus.CONFLICT, ErrorCode.DUPLICATE_OPEN_ACTIVITY, "該團購範本目前已有進行中的活動");
    }

    public static ApiException invalidAdminCode() {
        return new ApiException(HttpStatus.FORBIDDEN, ErrorCode.INVALID_ADMIN_CODE, "管理員驗證碼缺失或錯誤");
    }
}
