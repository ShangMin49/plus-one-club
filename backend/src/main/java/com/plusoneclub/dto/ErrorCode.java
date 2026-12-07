package com.plusoneclub.dto;

/**
 * 統一錯誤碼列舉，對應 OpenAPI ErrorCode。
 */
public enum ErrorCode {
    VALIDATION_ERROR,
    ACTIVITY_NOT_FOUND,
    REGISTRATION_NOT_FOUND,
    ACTIVITY_CLOSED,
    CAPACITY_EXCEEDED,
    INVALID_AUTH_CODE,
    INTERNAL_ERROR
}
