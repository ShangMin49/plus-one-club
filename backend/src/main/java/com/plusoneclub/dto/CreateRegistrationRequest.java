package com.plusoneclub.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 報名 +1 請求 DTO，對應 OpenAPI CreateRegistrationRequest。
 */
public record CreateRegistrationRequest(
        @NotBlank(message = "參加者暱稱不可為空")
        @Size(max = 50, message = "參加者暱稱長度不可超過 50 字")
        String participantName,

        @NotNull(message = "報名數量不可為空")
        @Min(value = 1, message = "報名數量至少須為 1")
        Integer quantity,

        @Size(max = 255, message = "備註最多 255 字")
        String note
) {
}
