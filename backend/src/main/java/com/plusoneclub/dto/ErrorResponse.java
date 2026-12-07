package com.plusoneclub.dto;

import java.time.Instant;
import java.util.List;

/**
 * 統一錯誤回應 DTO，對應 OpenAPI ErrorResponse。
 */
public record ErrorResponse(
        ErrorCode code,
        String message,
        Instant timestamp,
        List<FieldErrorDetail> fieldErrors
) {
}
