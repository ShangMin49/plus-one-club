package com.plusoneclub.dto;

/**
 * 欄位驗證錯誤明細 DTO，對應 OpenAPI FieldError。
 */
public record FieldErrorDetail(
        String field,
        String message
) {
}
