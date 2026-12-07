package com.plusoneclub.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 團主確認或取消確認報名請求 DTO，對應 OpenAPI ConfirmRegistrationRequest。
 */
public record ConfirmRegistrationRequest(
        @NotNull(message = "confirmed 欄位不可為空")
        Boolean confirmed
) {
}
